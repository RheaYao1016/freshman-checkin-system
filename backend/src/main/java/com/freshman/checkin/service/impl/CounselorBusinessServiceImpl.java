package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.freshman.checkin.common.PageResult;
import com.freshman.checkin.common.ResultCode;
import com.freshman.checkin.dto.CounselorStudentUpdateDTO;
import com.freshman.checkin.dto.CounselorStudentQueryDTO;
import com.freshman.checkin.dto.FinalCheckinDTO;
import com.freshman.checkin.dto.ItemIssueDTO;
import com.freshman.checkin.dto.MaterialReviewDTO;
import com.freshman.checkin.entity.ItemIssueRecord;
import com.freshman.checkin.entity.Student;
import com.freshman.checkin.entity.StudentDetail;
import com.freshman.checkin.entity.StudentMaterial;
import com.freshman.checkin.exception.BusinessException;
import com.freshman.checkin.mapper.ClassCounselorMapper;
import com.freshman.checkin.mapper.StatisticsMapper;
import com.freshman.checkin.mapper.StudentMapper;
import com.freshman.checkin.service.AdminBusinessService;
import com.freshman.checkin.service.CounselorBusinessService;
import com.freshman.checkin.service.ItemIssueRecordService;
import com.freshman.checkin.service.OperationLogHelper;
import com.freshman.checkin.service.StudentDetailService;
import com.freshman.checkin.service.StudentMaterialService;
import com.freshman.checkin.vo.AdminStudentListVO;
import com.freshman.checkin.vo.CounselorClassVO;
import com.freshman.checkin.vo.CounselorStatisticsVO;
import com.freshman.checkin.vo.StudentDetailVO;
import com.freshman.checkin.vo.StudentIssuedItemVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.servlet.http.HttpServletResponse;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
/**
 * KEYWORD: 辅导员业务服务 班级隔离 权限校验 class_counselor关联
 * 辅导员只能操作自己负责班级的学生(通过 classIds 限定查询范围)。涉及权限校验和班级范围过滤。
 */
public class CounselorBusinessServiceImpl implements CounselorBusinessService {

    private final ClassCounselorMapper classCounselorMapper;
    private final StudentMapper studentMapper;
    private final StudentDataAssembler studentDataAssembler;
    private final StatisticsMapper statisticsMapper;
    private final StudentMaterialService studentMaterialService;
    private final AdminBusinessService adminBusinessService;
    private final StudentDetailService studentDetailService;
    private final OperationLogHelper operationLogHelper;
    private final ItemIssueRecordService itemIssueRecordService;

    public CounselorBusinessServiceImpl(ClassCounselorMapper classCounselorMapper,
                                        StudentMapper studentMapper,
                                        StudentDataAssembler studentDataAssembler,
                                        StatisticsMapper statisticsMapper,
                                        StudentMaterialService studentMaterialService,
                                        AdminBusinessService adminBusinessService,
                                        StudentDetailService studentDetailService,
                                        OperationLogHelper operationLogHelper,
                                        ItemIssueRecordService itemIssueRecordService) {
        this.classCounselorMapper = classCounselorMapper;
        this.studentMapper = studentMapper;
        this.studentDataAssembler = studentDataAssembler;
        this.statisticsMapper = statisticsMapper;
        this.studentMaterialService = studentMaterialService;
        this.adminBusinessService = adminBusinessService;
        this.studentDetailService = studentDetailService;
        this.operationLogHelper = operationLogHelper;
        this.itemIssueRecordService = itemIssueRecordService;
    }

    /**
     * 获取当前辅导员所管理的班级列表。通过 class_counselor 表关联查询。
     */
        @Override
    public List<CounselorClassVO> getCounselorClasses(Long userId) {
        return classCounselorMapper.selectCounselorClassesByUserId(userId);
    }

    @Override
    public PageResult<AdminStudentListVO> getStudents(Long userId, CounselorStudentQueryDTO queryDTO) {
        sanitizeStudentQuery(queryDTO);
        List<Long> classIds = getClassIds(userId);
        if (classIds.isEmpty()) {
            return new PageResult<>(0L, queryDTO.getPageNum(), queryDTO.getPageSize(), Collections.emptyList());
        }
        if (queryDTO.getClassId() != null && !classIds.contains(queryDTO.getClassId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "No permission to access this class");
        }
        Page<AdminStudentListVO> page = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());
        List<AdminStudentListVO> records = studentMapper.selectCounselorStudentPage(page, queryDTO, classIds);
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), records);
    }

    /**
     * 获取本班学生详情。权限校验：确认该学生属于辅导员管理的班级之一。
     */
        @Override
    public StudentDetailVO getStudentDetail(Long userId, Long studentId) {
        assertStudentAccessible(userId, studentId);
        return studentDataAssembler.buildStudentDetail(studentId);
    }

    @Override
    public List<StudentIssuedItemVO> getStudentIssuedItems(Long userId, Long studentId) {
        assertStudentAccessible(userId, studentId);
        return adminBusinessService.getStudentIssuedItems(studentId);
    }

    @Override
    public CounselorStatisticsVO getStatistics(Long userId) {
        List<Long> classIds = getClassIds(userId);
        if (classIds.isEmpty()) {
            CounselorStatisticsVO vo = new CounselorStatisticsVO();
            vo.setClassCount(0L);
            vo.setTotalStudents(0L);
            vo.setInfoCompletedCount(0L);
            vo.setMaterialCompletedCount(0L);
            vo.setPaidCount(0L);
            vo.setRegisteredCount(0L);
            vo.setItemsIssuedCount(0L);
            vo.setFinalCheckedCount(0L);
            vo.setAbnormalCount(0L);
            vo.setFinalRate(0D);
            return vo;
        }
        return statisticsMapper.selectCounselorStatistics(classIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reviewMaterial(Long userId, Long studentMaterialId, MaterialReviewDTO dto, Long operatorId, String operatorName, String operatorRole) {
        StudentMaterial material = studentMaterialService.getById(studentMaterialId);
        if (material == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Student material record not found");
        }
        assertStudentAccessible(userId, material.getStudentId());
        adminBusinessService.reviewMaterial(studentMaterialId, dto, operatorId, operatorName, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void restoreMaterial(Long userId, Long studentMaterialId, Long operatorId, String operatorName, String operatorRole) {
        StudentMaterial material = studentMaterialService.getById(studentMaterialId);
        if (material == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Student material record not found");
        }
        assertStudentAccessible(userId, material.getStudentId());
        adminBusinessService.restoreMaterial(studentMaterialId, operatorId, operatorName, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmPay(Long userId, Long studentId, Long operatorId, String operatorName, String operatorRole) {
        assertStudentAccessible(userId, studentId);
        adminBusinessService.confirmPay(studentId, operatorId, operatorName, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmRegister(Long userId, Long studentId, Long operatorId, String operatorName, String operatorRole) {
        assertStudentAccessible(userId, studentId);
        adminBusinessService.confirmRegister(studentId, operatorId, operatorName, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finalCheckin(Long userId, Long studentId, FinalCheckinDTO dto, Long operatorId, String operatorName, String operatorRole) {
        assertStudentAccessible(userId, studentId);
        adminBusinessService.finalCheckin(studentId, dto, operatorId, operatorName, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void issueItem(Long userId, Long issueRecordId, ItemIssueDTO dto, Long operatorId, String operatorName, String operatorRole) {
        ItemIssueRecord issueRecord = itemIssueRecordService.getById(issueRecordId);
        if (issueRecord == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Issue record not found");
        }
        assertStudentAccessible(userId, issueRecord.getStudentId());
        adminBusinessService.issueItem(issueRecordId, dto, operatorId, operatorName, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStudentProfile(Long userId, Long studentId, CounselorStudentUpdateDTO dto, Long operatorId, String operatorName, String operatorRole) {
        assertStudentAccessible(userId, studentId);
        StudentDetail detail = studentDataAssembler.getStudentDetailEntity(studentId);
        detail.setPhone(dto.getPhone());
        detail.setEmail(dto.getEmail());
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
        studentDetailService.updateById(detail);

        operationLogHelper.log("COUNSELOR_STUDENT", "UPDATE_STUDENT_PROFILE", "辅导员编辑本班学生补充信息",
                studentId, "student_detail", operatorId, operatorName, operatorRole);
    }

    /**
     * 导出本班学生列表为CSV。
     */
        @Override
    public void exportStudents(Long userId, CounselorStudentQueryDTO queryDTO, HttpServletResponse response) {
        sanitizeStudentQuery(queryDTO);
        List<Long> classIds = getClassIds(userId);
        if (classIds.isEmpty()) {
            writeCsv(response, "counselor_students_filtered.csv", Collections.singletonList("message"),
                    Collections.singletonList(Collections.singletonList("暂无可导出的学生数据")));
            return;
        }
        if (queryDTO.getClassId() != null && !classIds.contains(queryDTO.getClassId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "No permission to access this class");
        }
        List<AdminStudentListVO> records = studentMapper.selectCounselorStudentExportList(queryDTO, classIds);
        writeCsv(response, "counselor_students_filtered.csv", java.util.Arrays.asList(
                "admissionNo", "studentNo", "name", "gender", "studentStatus", "collegeName", "majorName", "className", "dormInfo",
                "arrivalTime", "materialCompleted", "paid", "registered", "itemsIssued", "finalChecked", "currentStep", "abnormalFlag"
        ), records.stream().map(item -> java.util.Arrays.asList(
                valueOf(item.getAdmissionNo()), valueOf(item.getStudentNo()), valueOf(item.getName()), valueOf(item.getGender()), valueOf(item.getStudentStatus()),
                valueOf(item.getCollegeName()), valueOf(item.getMajorName()), valueOf(item.getClassName()), valueOf(item.getDormInfo()),
                valueOf(item.getArrivalTime()), valueOf(item.getMaterialCompleted()), valueOf(item.getPaid()), valueOf(item.getRegistered()),
                valueOf(item.getItemsIssued()), valueOf(item.getFinalChecked()), valueOf(item.getCurrentStep()), valueOf(item.getAbnormalFlag())
        )).collect(Collectors.toList()));
    }

    private List<Long> getClassIds(Long userId) {
        return classCounselorMapper.selectClassIdsByUserId(userId);
    }

    // KEYWORD: assertStudentAccessible 辅导员权限校验 班级隔离 class_counselor查班级
    private void assertStudentAccessible(Long userId, Long studentId) {
        Student student = studentDataAssembler.getStudentById(studentId);
        if (!getClassIds(userId).contains(student.getClassId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "No permission to access this student");
        }
    }

    private void writeCsv(HttpServletResponse response, List<String> headers, List<List<String>> rows) {
        writeCsv(response, "counselor_students_filtered.csv", headers, rows);
    }

    private void sanitizeStudentQuery(CounselorStudentQueryDTO queryDTO) {
        if (queryDTO == null) {
            return;
        }
        if (!StringUtils.hasText(queryDTO.getKeyword())) {
            queryDTO.setKeyword(null);
            return;
        }
        String compact = queryDTO.getKeyword().replaceAll("\\s+", "");
        queryDTO.setKeyword(StringUtils.hasText(compact) ? compact : null);
    }

    private void writeCsv(HttpServletResponse response, String fileName, List<String> headers, List<List<String>> rows) {
        response.setCharacterEncoding(java.nio.charset.StandardCharsets.UTF_8.name());
        response.setContentType("text/csv;charset=UTF-8");
        try {
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" +
                    java.net.URLEncoder.encode(fileName, java.nio.charset.StandardCharsets.UTF_8.name()));
            java.io.Writer writer = new java.io.OutputStreamWriter(response.getOutputStream(), java.nio.charset.StandardCharsets.UTF_8);
            writer.write('\uFEFF');
            writer.write(toCsvRow(headers));
            writer.write("\n");
            for (List<String> row : rows) {
                writer.write(toCsvRow(row));
                writer.write("\n");
            }
            writer.flush();
        } catch (java.io.IOException exception) {
            throw new BusinessException(ResultCode.FAIL, "导出 CSV 失败: " + exception.getMessage());
        }
    }

    private String toCsvRow(List<String> values) {
        return values.stream().map(this::escapeCsv).collect(Collectors.joining(","));
    }

    private String escapeCsv(String value) {
        String safe = value == null ? "" : value;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }

    private String valueOf(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
