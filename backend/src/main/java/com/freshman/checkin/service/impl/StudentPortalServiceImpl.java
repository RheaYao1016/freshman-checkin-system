package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.freshman.checkin.entity.CheckinStatus;
import com.freshman.checkin.entity.FileRecord;
import com.freshman.checkin.entity.Student;
import com.freshman.checkin.entity.StudentDetail;
import com.freshman.checkin.entity.SysUser;
import com.freshman.checkin.common.ResultCode;
import com.freshman.checkin.exception.BusinessException;
import com.freshman.checkin.service.FileRecordService;
import com.freshman.checkin.service.CheckinStatusService;
import com.freshman.checkin.service.OperationLogHelper;
import com.freshman.checkin.service.StudentDetailService;
import com.freshman.checkin.service.StudentPortalService;
import com.freshman.checkin.service.SysUserService;
import com.freshman.checkin.dto.StudentProfileUpdateDTO;
import com.freshman.checkin.vo.StudentAssignmentVO;
import com.freshman.checkin.vo.StudentCheckinVO;
import com.freshman.checkin.vo.StudentIssuedItemVO;
import com.freshman.checkin.vo.StudentMaterialVO;
import com.freshman.checkin.vo.StudentPaymentVO;
import com.freshman.checkin.vo.StudentProfileVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 学生端门户服务。
 * 处理学生个人资料查询/更新、报到进度查看、材料列表、发放事项等操作。
 * 学生只能操作本人的数据（通过 userId 关联）。
 */
@Service
public class StudentPortalServiceImpl implements StudentPortalService {

    private static final Set<String> ALLOWED_EXTENSIONS = new HashSet<>(Arrays.asList("pdf", "jpg", "jpeg", "png"));
    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024;

    private final StudentDataAssembler studentDataAssembler;
    private final StudentDetailService studentDetailService;
    private final CheckinStatusService checkinStatusService;
    private final SysUserService sysUserService;
    private final OperationLogHelper operationLogHelper;
    private final FileRecordService fileRecordService;
    private final Path uploadRoot;

    public StudentPortalServiceImpl(StudentDataAssembler studentDataAssembler,
                                    StudentDetailService studentDetailService,
                                    CheckinStatusService checkinStatusService,
                                    SysUserService sysUserService,
                                    OperationLogHelper operationLogHelper,
                                    FileRecordService fileRecordService,
                                    @Value("${app.upload.root-path}") String uploadRootPath) {
        this.studentDataAssembler = studentDataAssembler;
        this.studentDetailService = studentDetailService;
        this.checkinStatusService = checkinStatusService;
        this.sysUserService = sysUserService;
        this.operationLogHelper = operationLogHelper;
        this.fileRecordService = fileRecordService;
        this.uploadRoot = resolveUploadRoot(uploadRootPath);
    }

    /**
     * 获取当前登录学生的个人资料。
     * 通过 userId 找到关联的 student 记录，聚合基础信息 + 补充信息。
     * 身份证号会做脱敏处理（前后各保留4位，中间隐藏）。
     */
    @Override
    public StudentProfileVO getProfile(Long userId) {
        Student student = studentDataAssembler.getStudentByUserId(userId);
        return studentDataAssembler.buildProfile(student.getId());
    }

    /**
     * 更新学生个人补充信息。
     * 涉及事务（@Transactional）：需要保证 student_detail 更新 + checkin_status 推进一致。
     *
     * 流程控制：首次填写时设置 fillStatus 并记录 submitTime，
     * 同时推进 checkin_status.currentStep 从 NOT_STARTED 到 INFO_COMPLETED。
     * 非首次更新时不重复推进步骤。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProfile(Long userId, StudentProfileUpdateDTO dto, Long operatorId) {
        Student student = studentDataAssembler.getStudentByUserId(userId);
        StudentDetail detail = studentDataAssembler.getStudentDetailEntity(student.getId());
        detail.setPhone(dto.getPhone());
        detail.setEmail(dto.getEmail());
        detail.setNation(dto.getNation());
        detail.setPoliticalStatus(dto.getPoliticalStatus());
        detail.setNativePlace(dto.getNativePlace());
        detail.setCurrentAddress(dto.getCurrentAddress());
        detail.setFamilyAddress(dto.getFamilyAddress());
        detail.setEmergencyContactName(dto.getEmergencyContactName());
        detail.setEmergencyContactRelation(dto.getEmergencyContactRelation());
        detail.setEmergencyContactPhone(dto.getEmergencyContactPhone());
        detail.setArrivalTime(dto.getArrivalTime());
        detail.setArrivalStation(dto.getArrivalStation());
        detail.setTransportType(dto.getTransportType());
        detail.setNeedPickup(dto.getNeedPickup());
        detail.setHealthNote(dto.getHealthNote());
        detail.setRemark(dto.getRemark());
        detail.setSubmitTime(LocalDateTime.now());
        boolean profileCompleted = StringUtils.hasText(dto.getPhone())
                && StringUtils.hasText(dto.getFamilyAddress())
                && StringUtils.hasText(dto.getEmergencyContactName())
                && StringUtils.hasText(dto.getEmergencyContactPhone());
        detail.setFillStatus(profileCompleted ? 1 : 0);
        studentDetailService.updateById(detail);

        CheckinStatus status = studentDataAssembler.getCheckinStatusEntity(student.getId());
        CheckinStatus originalStatus = CheckinStatusProgressSupport.copyOf(status);
        status.setInfoCompleted(profileCompleted ? 1 : 0);
        status.setInfoCompletedTime(CheckinStatusProgressSupport.resolveCompletedTime(
                status.getInfoCompleted(),
                status.getInfoCompletedTime(),
                LocalDateTime.now()
        ));
        status.setCurrentStep(CheckinStatusProgressSupport.resolveCurrentStep(status));
        if (CheckinStatusProgressSupport.hasInfoProgressChange(originalStatus, status)) {
            checkinStatusService.updateById(status);
        }

        SysUser user = sysUserService.getById(operatorId);
        operationLogHelper.log("STUDENT_PROFILE", "UPDATE_PROFILE", "学生更新个人补充信息",
                student.getId(), "student", operatorId,
                user == null ? null : user.getRealName(),
                user == null ? null : user.getRole());
    }

    /**
     * 获取学生的分班/专业/宿舍/辅导员分配信息。
     * 跨 college、major、class_info、dorm_room、dorm_building、counselor 多表联查。
     */
    @Override
    public StudentAssignmentVO getAssignment(Long userId) {
        Student student = studentDataAssembler.getStudentByUserId(userId);
        return studentDataAssembler.buildAssignment(student.getId());
    }

    /**
     * 获取学生报到进度。
     * 返回6个步骤的完成状态、时间戳、进度百分比。
     */
    @Override
    public StudentCheckinVO getCheckin(Long userId) {
        Student student = studentDataAssembler.getStudentByUserId(userId);
        return studentDataAssembler.buildCheckin(student.getId());
    }

    @Override
    public StudentPaymentVO getPayment(Long userId) {
        Student student = studentDataAssembler.getStudentByUserId(userId);
        return studentDataAssembler.buildPayment(student.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitPayment(Long userId, MultipartFile file, String note) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "请上传缴费凭证");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "上传文件过大，请上传 20MB 以内的 PDF、JPG 或 PNG 文件。");
        }
        Student student = studentDataAssembler.getStudentByUserId(userId);
        CheckinStatus status = studentDataAssembler.getCheckinStatusEntity(student.getId());
        if (status.getPaid() != null && status.getPaid() == 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "该学生已完成缴费确认，不能再次提交凭证");
        }
        String originalName = file.getOriginalFilename();
        String extension = getExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "请上传 PDF、JPG 或 PNG 格式文件。");
        }

        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        String relativePath = "payments/" + student.getId() + "/" + storedName;
        Path target = uploadRoot.resolve(relativePath).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new BusinessException(ResultCode.FAIL, "非法文件路径");
        }
        try {
            Files.createDirectories(target.getParent());
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            throw new BusinessException(ResultCode.FAIL, "保存文件失败: " + exception.getMessage());
        }

        FileRecord fileRecord = new FileRecord();
        fileRecord.setStudentId(student.getId());
        fileRecord.setStudentMaterialId(null);
        fileRecord.setUploaderId(userId);
        fileRecord.setFileType("PAYMENT_PROOF");
        fileRecord.setOriginalName(originalName);
        fileRecord.setStoredName(storedName);
        fileRecord.setFilePath(relativePath);
        fileRecord.setFileSize(file.getSize());
        fileRecord.setMimeType(file.getContentType());
        fileRecord.setUploadTime(LocalDateTime.now());
        fileRecord.setReviewStatus("SUBMITTED");
        fileRecord.setStatus(1);
        fileRecord.setRemark(normalizeNote(note));
        fileRecordService.save(fileRecord);

        CheckinStatus originalStatus = CheckinStatusProgressSupport.copyOf(status);
        status.setPaymentSubmitted(1);
        status.setPaymentSubmittedTime(LocalDateTime.now());
        status.setPaymentProofFileId(fileRecord.getId());
        status.setPaymentProofNote(normalizeNote(note));
        if (CheckinStatusProgressSupport.hasPaymentSubmissionChange(originalStatus, status)) {
            checkinStatusService.updateById(status);
        }

        operationLogHelper.log("CHECKIN", "SUBMIT_PAYMENT_PROOF", "学生提交缴费凭证",
                student.getId(), "student", userId, student.getAdmissionNo(), "STUDENT");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdrawPayment(Long userId) {
        Student student = studentDataAssembler.getStudentByUserId(userId);
        CheckinStatus status = studentDataAssembler.getCheckinStatusEntity(student.getId());
        if (status.getPaid() != null && status.getPaid() == 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "该学生已完成缴费确认，不能撤回凭证");
        }
        if (status.getPaymentSubmitted() == null || status.getPaymentSubmitted() != 1) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "当前没有可撤回的缴费提交");
        }
        CheckinStatus originalStatus = CheckinStatusProgressSupport.copyOf(status);
        status.setPaymentSubmitted(0);
        status.setPaymentSubmittedTime(null);
        status.setPaymentProofFileId(null);
        status.setPaymentProofNote(null);
        if (CheckinStatusProgressSupport.hasPaymentSubmissionChange(originalStatus, status)) {
            checkinStatusService.updateById(status);
        }

        operationLogHelper.log("CHECKIN", "WITHDRAW_PAYMENT_PROOF", "学生撤回缴费凭证",
                student.getId(), "student", userId, student.getAdmissionNo(), "STUDENT");
    }

    /**
     * 获取学生材料清单。
     * 返回该学生所有需提交的材料及状态、审核历史。
     */
    @Override
    public List<StudentMaterialVO> getMaterials(Long userId) {
        Student student = studentDataAssembler.getStudentByUserId(userId);
        return studentDataAssembler.buildMaterials(student.getId());
    }

    /**
     * 获取学生发放事项。
     * 返回校园卡、宿舍钥匙等物品的发放状态和编号。
     */
    @Override
    public List<StudentIssuedItemVO> getIssuedItems(Long userId) {
        Student student = studentDataAssembler.getStudentByUserId(userId);
        return studentDataAssembler.buildIssuedItems(student.getId());
    }

    private String getExtension(String fileName) {
        if (!StringUtils.hasText(fileName) || !fileName.contains(".")) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "文件名不合法");
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private String normalizeNote(String note) {
        return StringUtils.hasText(note) ? note.trim() : null;
    }

    private Path resolveUploadRoot(String uploadRootPath) {
        Path configured = Paths.get(uploadRootPath).normalize();
        if (configured.isAbsolute()) {
            return configured;
        }
        Path currentWorkingDir = Paths.get("").toAbsolutePath().normalize();
        Path directCandidate = currentWorkingDir.resolve(configured).normalize();
        if (Files.exists(directCandidate)) {
            return directCandidate;
        }
        Path parent = currentWorkingDir.getParent();
        if (parent != null) {
            Path parentCandidate = parent.resolve(configured).normalize();
            if (Files.exists(parentCandidate)) {
                return parentCandidate;
            }
            if ("backend".equalsIgnoreCase(currentWorkingDir.getFileName().toString())) {
                return parentCandidate;
            }
        }
        return directCandidate;
    }
}
