package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.freshman.checkin.common.ResultCode;
import com.freshman.checkin.constant.MaterialStatusConstants;
import com.freshman.checkin.entity.CheckinStatus;
import com.freshman.checkin.entity.FileRecord;
import com.freshman.checkin.entity.MaterialType;
import com.freshman.checkin.entity.Student;
import com.freshman.checkin.entity.StudentMaterial;
import com.freshman.checkin.exception.BusinessException;
import com.freshman.checkin.mapper.ClassCounselorMapper;
import com.freshman.checkin.service.FileRecordService;
import com.freshman.checkin.service.CheckinStatusService;
import com.freshman.checkin.service.MaterialFileService;
import com.freshman.checkin.service.MaterialStatusFlowService;
import com.freshman.checkin.service.MaterialTypeService;
import com.freshman.checkin.service.OperationLogHelper;
import com.freshman.checkin.service.StudentMaterialService;
import com.freshman.checkin.vo.FileDownloadVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
/**
 * 材料文件上传/下载服务。处理学生上传材料文件、标记线下已提交、各类角色下载文件等操作。文件类型仅限PDF/JPG/PNG，大小≤20MB。
 */
public class MaterialFileServiceImpl implements MaterialFileService {

    private static final Set<String> ALLOWED_EXTENSIONS = new HashSet<>(Arrays.asList("pdf", "jpg", "jpeg", "png"));
    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024;
    private static final Map<String, String> MIME_TYPES = new HashMap<>();

    static {
        MIME_TYPES.put("pdf", "application/pdf");
        MIME_TYPES.put("jpg", "image/jpeg");
        MIME_TYPES.put("jpeg", "image/jpeg");
        MIME_TYPES.put("png", "image/png");
    }

    private final StudentDataAssembler studentDataAssembler;
    private final StudentMaterialService studentMaterialService;
    private final MaterialTypeService materialTypeService;
    private final FileRecordService fileRecordService;
    private final CheckinStatusService checkinStatusService;
    private final MaterialStatusFlowService materialStatusFlowService;
    private final ClassCounselorMapper classCounselorMapper;
    private final OperationLogHelper operationLogHelper;
    private final Path uploadRoot;

    public MaterialFileServiceImpl(StudentDataAssembler studentDataAssembler,
                                   StudentMaterialService studentMaterialService,
                                   MaterialTypeService materialTypeService,
                                   FileRecordService fileRecordService,
                                   CheckinStatusService checkinStatusService,
                                   MaterialStatusFlowService materialStatusFlowService,
                                   ClassCounselorMapper classCounselorMapper,
                                   OperationLogHelper operationLogHelper,
                                   @Value("${app.upload.root-path}") String uploadRootPath) {
        this.studentDataAssembler = studentDataAssembler;
        this.studentMaterialService = studentMaterialService;
        this.materialTypeService = materialTypeService;
        this.fileRecordService = fileRecordService;
        this.checkinStatusService = checkinStatusService;
        this.materialStatusFlowService = materialStatusFlowService;
        this.classCounselorMapper = classCounselorMapper;
        this.operationLogHelper = operationLogHelper;
        this.uploadRoot = resolveUploadRoot(uploadRootPath);
    }

    // KEYWORD: uploadStudentMaterial 文件上传 @Transactional 事务 file_record创建 重置material_completed
    @Override
    @Transactional(rollbackFor = Exception.class)
    /**
     * 学生上传材料文件。事务原因：需要保证文件保存 + file_record 创建 + student_material 更新 + checkin_status 重置一致。校验：文件类型仅PDF/JPG/PNG、大小≤20MB、路径穿越防御。流程控制：上传后重置 material_completed=0，回退流程步骤。
     */
        public void uploadStudentMaterial(Long userId, Long studentMaterialId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "上传文件不能为空");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "上传文件过大，请上传 20MB 以内的 PDF、JPG 或 PNG 文件。");
        }

        Student student = studentDataAssembler.getStudentByUserId(userId);
        StudentMaterial studentMaterial = assertStudentMaterialAccessible(student.getId(), studentMaterialId, "上传");
        MaterialType materialType = getMaterialType(studentMaterial);
        String submitMode = resolveSubmitMode(studentMaterial, materialType);
        validateUploadAllowed(studentMaterial, submitMode);

        String originalName = file.getOriginalFilename();
        String extension = getExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "请上传 PDF、JPG 或 PNG 格式文件。");
        }

        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        String relativePath = "materials/" + student.getId() + "/" + storedName;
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
        fileRecord.setStudentMaterialId(studentMaterial.getId());
        fileRecord.setUploaderId(userId);
        fileRecord.setFileType(materialType.getMaterialCode());
        fileRecord.setOriginalName(originalName);
        fileRecord.setStoredName(storedName);
        fileRecord.setFilePath(relativePath);
        fileRecord.setFileSize(file.getSize());
        fileRecord.setMimeType(file.getContentType());
        fileRecord.setUploadTime(LocalDateTime.now());
        fileRecord.setReviewStatus(MaterialStatusConstants.PENDING);
        fileRecord.setStatus(1);
        fileRecordService.save(fileRecord);

        studentMaterial.setLatestFileId(fileRecord.getId());
        studentMaterial.setMaterialStatus(MaterialStatusConstants.SUBMITTED);
        studentMaterial.setSubmitTime(LocalDateTime.now());
        studentMaterial.setReviewerId(null);
        studentMaterial.setReviewTime(null);
        studentMaterial.setReviewComment(null);
        studentMaterialService.updateById(studentMaterial);
        resetMaterialCompleted(student.getId());
        materialStatusFlowService.refreshCheckinStatusForMaterials(student.getId(), null);

        operationLogHelper.log("MATERIAL_FILE", "UPLOAD_FILE", "学生上传材料文件",
                fileRecord.getId(), "file_record", userId, student.getAdmissionNo(), "STUDENT");
    }

    // KEYWORD: offlineSubmitStudentMaterial 线下提交 ONSITE模式 无需文件 latestFileId=null
    @Override
    @Transactional(rollbackFor = Exception.class)
    /**
     * 学生标记材料为线下已提交。适用于 submitMode=ONSITE 或 BOTH 的材料。无需上传文件，仅更新状态为 SUBMITTED。
     */
        public void offlineSubmitStudentMaterial(Long userId, Long studentMaterialId) {
        Student student = studentDataAssembler.getStudentByUserId(userId);
        StudentMaterial studentMaterial = assertStudentMaterialAccessible(student.getId(), studentMaterialId, "提交");
        MaterialType materialType = getMaterialType(studentMaterial);
        String submitMode = resolveSubmitMode(studentMaterial, materialType);
        validateOfflineSubmitAllowed(studentMaterial, submitMode);

        studentMaterial.setMaterialStatus(MaterialStatusConstants.SUBMITTED);
        studentMaterial.setSubmitTime(LocalDateTime.now());
        studentMaterial.setLatestFileId(null);
        studentMaterial.setReviewerId(null);
        studentMaterial.setReviewTime(null);
        studentMaterial.setReviewComment(null);
        studentMaterialService.updateById(studentMaterial);
        resetMaterialCompleted(student.getId());
        materialStatusFlowService.refreshCheckinStatusForMaterials(student.getId(), null);

        operationLogHelper.log("STUDENT_MATERIAL", "OFFLINE_SUBMIT", "学生确认线下提交材料",
                studentMaterial.getId(), "student_material", userId, student.getAdmissionNo(), "STUDENT");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdrawStudentMaterial(Long userId, Long studentMaterialId) {
        Student student = studentDataAssembler.getStudentByUserId(userId);
        StudentMaterial studentMaterial = assertStudentMaterialAccessible(student.getId(), studentMaterialId, "撤回");
        if (!MaterialStatusConstants.SUBMITTED.equals(studentMaterial.getMaterialStatus())) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "仅待审核的材料可以撤回");
        }

        studentMaterial.setMaterialStatus(MaterialStatusConstants.PENDING);
        studentMaterial.setSubmitTime(null);
        studentMaterial.setReviewerId(null);
        studentMaterial.setReviewTime(null);
        studentMaterial.setReviewComment(null);
        studentMaterial.setLatestFileId(null);
        studentMaterialService.updateById(studentMaterial);
        resetMaterialCompleted(student.getId());
        materialStatusFlowService.refreshCheckinStatusForMaterials(student.getId(), null);

        operationLogHelper.log("STUDENT_MATERIAL", "WITHDRAW_SUBMISSION", "学生撤回材料提交",
                studentMaterial.getId(), "student_material", userId, student.getAdmissionNo(), "STUDENT");
    }

    /**
     * 学生下载自己的文件。校验文件归属：确认该文件属于当前登录学生。
     */
        @Override
    public FileDownloadVO getStudentFile(Long userId, Long fileId) {
        Student student = studentDataAssembler.getStudentByUserId(userId);
        FileRecord fileRecord = getFileRecord(fileId);
        if (!student.getId().equals(fileRecord.getStudentId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权限下载该文件");
        }
        return resolveFileDownload(fileRecord);
    }

    /**
     * 管理员下载任意学生文件。管理员可下载全校所有文件，无需归属校验。
     */
        @Override
    public FileDownloadVO getAdminFile(Long fileId) {
        return resolveFileDownload(getFileRecord(fileId));
    }

    @Override
    public FileDownloadVO getCounselorFile(Long userId, Long fileId) {
        FileRecord fileRecord = getFileRecord(fileId);
        Student student = studentDataAssembler.getStudentById(fileRecord.getStudentId());
        List<Long> classIds = classCounselorMapper.selectClassIdsByUserId(userId);
        if (!classIds.contains(student.getClassId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权限下载该文件");
        }
        return resolveFileDownload(fileRecord);
    }

    private FileRecord getFileRecord(Long fileId) {
        FileRecord fileRecord = fileRecordService.getOne(new LambdaQueryWrapper<FileRecord>()
                .eq(FileRecord::getId, fileId)
                .eq(FileRecord::getDeleted, 0)
                .last("LIMIT 1"));
        if (fileRecord == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文件不存在");
        }
        return fileRecord;
    }

    private StudentMaterial assertStudentMaterialAccessible(Long studentId, Long studentMaterialId, String action) {
        StudentMaterial studentMaterial = studentMaterialService.getById(studentMaterialId);
        if (studentMaterial == null || !studentId.equals(studentMaterial.getStudentId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权限" + action + "该材料");
        }
        return studentMaterial;
    }

    private MaterialType getMaterialType(StudentMaterial studentMaterial) {
        MaterialType materialType = materialTypeService.getById(studentMaterial.getMaterialTypeId());
        if (materialType == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "材料类型不存在");
        }
        return materialType;
    }

    private String resolveSubmitMode(StudentMaterial studentMaterial, MaterialType materialType) {
        String submitMode = StringUtils.hasText(studentMaterial.getSubmitMode())
                ? studentMaterial.getSubmitMode().trim()
                : materialType.getSubmitMode();
        if (!StringUtils.hasText(submitMode)) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "材料提交方式未配置");
        }
        return submitMode.trim().toUpperCase(Locale.ROOT);
    }

    private void validateUploadAllowed(StudentMaterial studentMaterial, String submitMode) {
        if (MaterialStatusConstants.APPROVED.equals(studentMaterial.getMaterialStatus())) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "该材料已审核通过，无需重复提交。");
        }
        if (!"ONLINE".equals(submitMode) && !"BOTH".equals(submitMode)) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "该材料属于线下提交材料，请点击“已线下提交”。");
        }
    }

    private void validateOfflineSubmitAllowed(StudentMaterial studentMaterial, String submitMode) {
        if ("ONLINE".equals(submitMode)) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "该材料需要线上上传文件，不能标记为线下提交。");
        }
        if (MaterialStatusConstants.APPROVED.equals(studentMaterial.getMaterialStatus())) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "该材料已审核通过，无需重复提交。");
        }
        if (MaterialStatusConstants.SUBMITTED.equals(studentMaterial.getMaterialStatus())) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "该材料已提交，请等待核验。");
        }
    }

    // KEYWORD: resetMaterialCompleted 重置材料完成标记 回退流程步骤 上传文件后触发
    private void resetMaterialCompleted(Long studentId) {
        CheckinStatus checkinStatus = studentDataAssembler.getCheckinStatusEntity(studentId);
        CheckinStatus originalStatus = CheckinStatusProgressSupport.copyOf(checkinStatus);
        checkinStatus.setMaterialCompleted(0);
        checkinStatus.setMaterialCompletedTime(null);
        checkinStatus.setMaterialOperatorId(null);
        checkinStatus.setCurrentStep(CheckinStatusProgressSupport.resolveCurrentStep(checkinStatus));
        if (CheckinStatusProgressSupport.hasMaterialProgressChange(originalStatus, checkinStatus)) {
            checkinStatusService.updateById(checkinStatus);
        }
    }

    private FileDownloadVO resolveFileDownload(FileRecord fileRecord) {
        Path target = resolveStoredPath(fileRecord.getFilePath());
        if (!target.startsWith(uploadRoot)) {
            throw new BusinessException(ResultCode.FAIL, "非法文件路径");
        }
        File file = target.toFile();
        if (!file.exists() || !file.isFile()) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文件不存在或已丢失");
        }
        return new FileDownloadVO(file, fileRecord.getOriginalName(),
                resolveMimeType(fileRecord, target));
    }

    private String getExtension(String fileName) {
        if (!StringUtils.hasText(fileName) || !fileName.contains(".")) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "文件名不合法");
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private Path resolveStoredPath(String filePath) {
        if (!StringUtils.hasText(filePath)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文件路径不存在");
        }
        String normalizedPath = filePath.trim().replace('\\', '/');
        if (normalizedPath.startsWith("/upload/")) {
            normalizedPath = normalizedPath.substring("/upload/".length());
        } else if (normalizedPath.startsWith("upload/")) {
            normalizedPath = normalizedPath.substring("upload/".length());
        } else if (normalizedPath.startsWith("/")) {
            normalizedPath = normalizedPath.substring(1);
        }
        return uploadRoot.resolve(normalizedPath).normalize();
    }

    private String resolveMimeType(FileRecord fileRecord, Path target) {
        if (StringUtils.hasText(fileRecord.getMimeType())) {
            return fileRecord.getMimeType();
        }
        String mimeType = MIME_TYPES.get(getExtension(fileRecord.getOriginalName()));
        if (mimeType != null) {
            return mimeType;
        }
        try {
            String detected = Files.probeContentType(target);
            if (StringUtils.hasText(detected)) {
                return detected;
            }
        } catch (IOException ignored) {
            // Ignore probe errors and fall back to a safe default.
        }
        return "application/octet-stream";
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
