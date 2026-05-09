package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.freshman.checkin.common.PageResult;
import com.freshman.checkin.common.ResultCode;
import com.freshman.checkin.constant.CheckinStepConstants;
import com.freshman.checkin.constant.IssueStatusConstants;
import com.freshman.checkin.dto.AdminStudentCreateDTO;
import com.freshman.checkin.dto.AdminStudentProfileUpdateDTO;
import com.freshman.checkin.dto.AdminStudentQueryDTO;
import com.freshman.checkin.dto.AdminUserCreateDTO;
import com.freshman.checkin.dto.AdminUserUpdateDTO;
import com.freshman.checkin.dto.BaseDataQueryDTO;
import com.freshman.checkin.dto.ClassInfoQueryDTO;
import com.freshman.checkin.dto.ClassInfoSaveDTO;
import com.freshman.checkin.dto.CollegeSaveDTO;
import com.freshman.checkin.dto.DormRoomQueryDTO;
import com.freshman.checkin.dto.DormRoomSaveDTO;
import com.freshman.checkin.dto.ImportBatchQueryDTO;
import com.freshman.checkin.dto.IssuedItemTypeSaveDTO;
import com.freshman.checkin.dto.MajorQueryDTO;
import com.freshman.checkin.dto.MajorSaveDTO;
import com.freshman.checkin.dto.MaterialTypeSaveDTO;
import com.freshman.checkin.dto.OperationLogQueryDTO;
import com.freshman.checkin.dto.UserQueryDTO;
import com.freshman.checkin.entity.CheckinStatus;
import com.freshman.checkin.entity.ClassInfo;
import com.freshman.checkin.entity.College;
import com.freshman.checkin.entity.Counselor;
import com.freshman.checkin.entity.DormBuilding;
import com.freshman.checkin.entity.DormRoom;
import com.freshman.checkin.entity.ImportBatch;
import com.freshman.checkin.entity.ImportErrorRecord;
import com.freshman.checkin.entity.IssuedItemType;
import com.freshman.checkin.entity.ItemIssueRecord;
import com.freshman.checkin.entity.Major;
import com.freshman.checkin.entity.MaterialType;
import com.freshman.checkin.entity.OperationLog;
import com.freshman.checkin.entity.Student;
import com.freshman.checkin.entity.StudentDetail;
import com.freshman.checkin.entity.StudentMaterial;
import com.freshman.checkin.entity.SysUser;
import com.freshman.checkin.exception.BusinessException;
import com.freshman.checkin.exception.ImportRowException;
import com.freshman.checkin.mapper.StudentMapper;
import com.freshman.checkin.service.AdminManagementService;
import com.freshman.checkin.service.CheckinStatusService;
import com.freshman.checkin.service.ClassInfoService;
import com.freshman.checkin.service.CollegeService;
import com.freshman.checkin.service.CounselorService;
import com.freshman.checkin.service.DormBuildingService;
import com.freshman.checkin.service.DormRoomService;
import com.freshman.checkin.service.ImportBatchService;
import com.freshman.checkin.service.ImportErrorRecordService;
import com.freshman.checkin.service.IssuedItemTypeService;
import com.freshman.checkin.service.ItemIssueRecordService;
import com.freshman.checkin.service.MajorService;
import com.freshman.checkin.service.MaterialTypeService;
import com.freshman.checkin.service.OperationLogHelper;
import com.freshman.checkin.service.OperationLogService;
import com.freshman.checkin.service.StudentDetailService;
import com.freshman.checkin.service.StudentMaterialService;
import com.freshman.checkin.service.StudentService;
import com.freshman.checkin.service.SysUserService;
import com.freshman.checkin.vo.AdminBaseOptionsVO;
import com.freshman.checkin.vo.AdminStudentListVO;
import com.freshman.checkin.vo.ClassInfoManageVO;
import com.freshman.checkin.vo.DormRoomManageVO;
import com.freshman.checkin.vo.ImportBatchResultVO;
import com.freshman.checkin.vo.ImportErrorDetailVO;
import com.freshman.checkin.vo.MajorManageVO;
import com.freshman.checkin.vo.StudentIssuedItemVO;
import com.freshman.checkin.vo.StudentMaterialVO;
import com.freshman.checkin.vo.UserManageVO;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 管理员端管理服务，包括：新生导入/创建/编辑/禁用、CSV导入导出、基础数据（学院/专业/班级/宿舍）CRUD、用户管理、操作日志查询。
 */
@Service
public class AdminManagementServiceImpl implements AdminManagementService {

    private static final String DEFAULT_PASSWORD = "123456";
    private static final String STUDENT_ACTIVATION_STATE_NOT_ACTIVATED = "NOT_ACTIVATED";
    private static final String STUDENT_ACTIVATION_STATE_ACTIVATED = "ACTIVATED";
    private static final String STUDENT_DISABLE_REASON_NOT_ACTIVATED = "未激活，无需禁用";
    private static final int IMPORT_TIME_FUTURE_TOLERANCE_DAYS = 1;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final List<String> IMPORT_HEADERS = Arrays.asList(
            "admissionNo", "name", "gender", "idCard", "birthDate", "enrollmentYear",
            "collegeCode", "majorCode", "classCode", "dormRoomId", "admissionType", "studentStatus", "phone", "email"
    );
    private static final List<String> LEGACY_IMPORT_HEADERS = Arrays.asList(
            "admissionNo", "studentNo", "name", "gender", "idCard", "birthDate", "enrollmentYear",
            "collegeCode", "majorCode", "classCode", "dormRoomId", "admissionType", "studentStatus", "phone", "email"
    );
    private static final Map<String, String> IMPORT_FIELD_LABELS = buildImportFieldLabels();
    private static final Map<String, SampleCsvDefinition> SAMPLE_CSV_DEFINITIONS = buildSampleDefinitions();
    private static final Pattern ADMISSION_NO_PATTERN = Pattern.compile("^ADM(\\d{4})(\\d{4})$");
    private static final Pattern DIGITS_PATTERN = Pattern.compile("^(\\d+)$");
    private static final Pattern STUDENT_NO_PATTERN = Pattern.compile("^(\\d{4})(\\d{4})(\\d{4})$");
    private static final int IMPORT_RAW_DATA_LIMIT = 120;
    private static final int SAMPLE_BIRTH_YEAR = 2006;

    private final StudentService studentService;
    private final StudentDetailService studentDetailService;
    private final CheckinStatusService checkinStatusService;
    private final StudentMaterialService studentMaterialService;
    private final ItemIssueRecordService itemIssueRecordService;
    private final MaterialTypeService materialTypeService;
    private final IssuedItemTypeService issuedItemTypeService;
    private final SysUserService sysUserService;
    private final CollegeService collegeService;
    private final CounselorService counselorService;
    private final MajorService majorService;
    private final ClassInfoService classInfoService;
    private final DormRoomService dormRoomService;
    private final DormBuildingService dormBuildingService;
    private final ImportBatchService importBatchService;
    private final ImportErrorRecordService importErrorRecordService;
    private final OperationLogService operationLogService;
    private final StudentMapper studentMapper;
    private final OperationLogHelper operationLogHelper;
    private final TransactionTemplate transactionTemplate;
    private final StudentDataAssembler studentDataAssembler;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AdminManagementServiceImpl(StudentService studentService,
                                      StudentDetailService studentDetailService,
                                      CheckinStatusService checkinStatusService,
                                      StudentMaterialService studentMaterialService,
                                      ItemIssueRecordService itemIssueRecordService,
                                      MaterialTypeService materialTypeService,
                                      IssuedItemTypeService issuedItemTypeService,
                                      SysUserService sysUserService,
                                      CollegeService collegeService,
                                      CounselorService counselorService,
                                      MajorService majorService,
                                      ClassInfoService classInfoService,
                                      DormRoomService dormRoomService,
                                      DormBuildingService dormBuildingService,
                                      ImportBatchService importBatchService,
                                      ImportErrorRecordService importErrorRecordService,
                                      OperationLogService operationLogService,
                                      StudentMapper studentMapper,
                                      OperationLogHelper operationLogHelper,
                                      TransactionTemplate transactionTemplate,
                                      StudentDataAssembler studentDataAssembler) {
        this.studentService = studentService;
        this.studentDetailService = studentDetailService;
        this.checkinStatusService = checkinStatusService;
        this.studentMaterialService = studentMaterialService;
        this.itemIssueRecordService = itemIssueRecordService;
        this.materialTypeService = materialTypeService;
        this.issuedItemTypeService = issuedItemTypeService;
        this.sysUserService = sysUserService;
        this.collegeService = collegeService;
        this.counselorService = counselorService;
        this.majorService = majorService;
        this.classInfoService = classInfoService;
        this.dormRoomService = dormRoomService;
        this.dormBuildingService = dormBuildingService;
        this.importBatchService = importBatchService;
        this.importErrorRecordService = importErrorRecordService;
        this.operationLogService = operationLogService;
        this.studentMapper = studentMapper;
        this.operationLogHelper = operationLogHelper;
        this.transactionTemplate = transactionTemplate;
        this.studentDataAssembler = studentDataAssembler;
    }

    /**
     * 创建学生（事务性操作）
     * <p>需要事务的原因：创建学生需要同时写入 sys_user、student、student_detail、checkin_status、student_material（多条）、item_issue_record（多条）</p>
     * <p>这些表之间通过 studentId 关联，必须全部成功或全部回滚</p>
     * <p>录取编号(admissionNo)是核心业务键，用于派生学号(studentNo)</p>
     * <p>注意：此方法当前直接抛出异常，禁止手工新增；实际创建逻辑见 createStudentInternal</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createStudent(AdminStudentCreateDTO dto, Long operatorId, String operatorName, String operatorRole) {
        throw new BusinessException(ResultCode.VALIDATION_ERROR, "学生基础数据仅允许通过导入建档，管理员页面不支持手工新增");
    }

    /**
     * 编辑学生补充信息
     * <p>admissionNo 和 studentNo 保持只读（核心业务键不允许修改）</p>
     * <p>涉及表：student、student_detail</p>
     * <p>根据填写完整性自动更新 checkin_status 中的 infoCompleted 和 currentStep</p>
     */
    // KEYWORD: updateStudent 编辑学生 @Transactional 事务 student_student_detail更新 operation_log写
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStudent(Long studentId, AdminStudentProfileUpdateDTO dto, Long operatorId, String operatorName, String operatorRole) {
        Student student = getStudent(studentId);
        StudentDetail detail = getStudentDetail(studentId);

        if (StringUtils.hasText(dto.getStudentStatus())) {
            student.setStudentStatus(dto.getStudentStatus().trim());
        }
        studentService.updateById(student);

        copyDetailFields(detail, dto);
        detail.setFillStatus(calculateFillStatus(dto));
        detail.setSubmitTime(detail.getFillStatus() == 1 ? LocalDateTime.now() : null);
        studentDetailService.updateById(detail);

        CheckinStatus status = getCheckinStatus(studentId);
        CheckinStatus originalStatus = CheckinStatusProgressSupport.copyOf(status);
        status.setInfoCompleted(detail.getFillStatus());
        status.setInfoCompletedTime(CheckinStatusProgressSupport.resolveCompletedTime(
                status.getInfoCompleted(),
                status.getInfoCompletedTime(),
                LocalDateTime.now()
        ));
        status.setCurrentStep(CheckinStatusProgressSupport.resolveCurrentStep(status));
        if (CheckinStatusProgressSupport.hasInfoProgressChange(originalStatus, status)) {
            checkinStatusService.updateById(status);
        }

        operationLogHelper.log("STUDENT", "UPDATE_STUDENT", "管理员编辑学生",
                studentId, "student", operatorId, operatorName, operatorRole);
    }

    /**
     * 启用学生
     * <p>同步修改 student 和 sys_user 两张表的状态</p>
     * <p>因为 student.status 和 sys_user.status 都需要更新为启用(1)</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enableStudent(Long studentId, Long operatorId, String operatorName, String operatorRole) {
        changeStudentStatus(studentId, 1);
        operationLogHelper.log("STUDENT", "ENABLE_STUDENT", "管理员启用学生",
                studentId, "student", operatorId, operatorName, operatorRole);
    }

    /**
     * 禁用学生
     * <p>同步修改 student 和 sys_user 两张表的状态</p>
     * <p>因为 student.status 和 sys_user.status 都需要更新为禁用(0)</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disableStudent(Long studentId, Long operatorId, String operatorName, String operatorRole) {
        changeStudentStatus(studentId, 0);
        operationLogHelper.log("STUDENT", "DISABLE_STUDENT", "管理员禁用学生",
                studentId, "student", operatorId, operatorName, operatorRole);
    }

    /**
     * 导出学生列表为 CSV
     * <p>使用流式写入 HttpServletResponse，包含报到进度各步骤的状态字段</p>
     */
    @Override
    public void exportStudents(AdminStudentQueryDTO queryDTO, HttpServletResponse response) {
        queryDTO.setKeyword(normalizeKeyword(queryDTO.getKeyword()));
        List<AdminStudentListVO> records = studentMapper.selectAdminStudentExportList(queryDTO);
        writeCsv(response, "students_filtered.csv", Arrays.asList(
                "admissionNo", "studentNo", "name", "gender", "studentStatus", "collegeName", "majorName", "className", "dormInfo",
                "arrivalTime", "infoCompleted", "materialCompleted", "paid", "registered", "itemsIssued", "finalChecked", "currentStep", "abnormalFlag"
        ), records.stream().map(item -> Arrays.asList(
                valueOf(item.getAdmissionNo()), valueOf(item.getStudentNo()), valueOf(item.getName()), valueOf(item.getGender()), valueOf(item.getStudentStatus()),
                valueOf(item.getCollegeName()), valueOf(item.getMajorName()), valueOf(item.getClassName()), valueOf(item.getDormInfo()),
                valueOf(item.getArrivalTime()), valueOf(item.getInfoCompleted()), valueOf(item.getMaterialCompleted()), valueOf(item.getPaid()), valueOf(item.getRegistered()),
                valueOf(item.getItemsIssued()), valueOf(item.getFinalChecked()), valueOf(item.getCurrentStep()), valueOf(item.getAbnormalFlag())
        )).collect(Collectors.toList()));
    }

    /**
     * 导出学生导入模板 CSV
     */
    @Override
    public void exportStudentTemplate(HttpServletResponse response) {
        writeCsv(response, "students-template.csv", IMPORT_HEADERS, Collections.singletonList(buildTemplateRow()));
    }

    /**
     * 导出学生导入示例 CSV
     */
    @Override
    public void exportStudentSample(String type, HttpServletResponse response) {
        String normalizedType = normalizeSampleType(type);
        if ("dynamic".equals(normalizedType)) {
            writeCsv(response, "freshman_import_动态示例.csv", IMPORT_HEADERS, buildDynamicSampleRows());
            return;
        }
        SampleCsvDefinition definition = SAMPLE_CSV_DEFINITIONS.get(normalizedType);
        if (definition == null) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "示例类型不存在: " + normalizedType);
        }
        List<List<String>> rows = "duplicate".equals(normalizedType)
                ? buildDuplicateSampleRows()
                : buildSampleRows(definition.getSeeds());
        writeCsv(response, definition.getFileName(), IMPORT_HEADERS, rows);
    }

    /**
     * 导出报到进度为 CSV
     * <p>使用流式写入 HttpServletResponse，包含各报到步骤的完成状态</p>
     */
    @Override
    public void exportCheckin(AdminStudentQueryDTO queryDTO, HttpServletResponse response) {
        queryDTO.setKeyword(normalizeKeyword(queryDTO.getKeyword()));
        List<AdminStudentListVO> records = studentMapper.selectAdminStudentExportList(queryDTO);
        writeCsv(response, "checkin_process_filtered.csv", Arrays.asList(
                "admissionNo", "studentNo", "name", "collegeName", "className", "currentStep",
                "infoCompleted", "materialCompleted", "paid", "registered", "itemsIssued", "finalChecked", "abnormalFlag"
        ), records.stream().map(item -> Arrays.asList(
                valueOf(item.getAdmissionNo()), valueOf(item.getStudentNo()), valueOf(item.getName()),
                valueOf(item.getCollegeName()), valueOf(item.getClassName()), valueOf(item.getCurrentStep()),
                valueOf(item.getInfoCompleted()), valueOf(item.getMaterialCompleted()), valueOf(item.getPaid()),
                valueOf(item.getRegistered()), valueOf(item.getItemsIssued()), valueOf(item.getFinalChecked()),
                valueOf(item.getAbnormalFlag())
        )).collect(Collectors.toList()));
    }

    /**
     * 导出材料审核记录为 CSV
     * <p>使用流式写入 HttpServletResponse，包含每位学生的各项材料审核状态</p>
     */
    @Override
    public void exportMaterials(AdminStudentQueryDTO queryDTO, HttpServletResponse response) {
        queryDTO.setKeyword(normalizeKeyword(queryDTO.getKeyword()));
        List<List<String>> rows = buildMaterialExportRows(queryDTO);
        writeCsv(response, "material_review_filtered.csv", Arrays.asList(
                "admissionNo", "studentNo", "name", "materialCode", "materialName", "submitMode", "requiredFlag",
                "materialStatus", "submitTime", "reviewTime", "reviewComment", "latestFileId", "fileName"
        ), rows);
    }

    /**
     * 导出物品发放记录为 CSV
     * <p>使用流式写入 HttpServletResponse，包含每位学生的各项物品发放状态</p>
     */
    @Override
    public void exportIssuedItems(AdminStudentQueryDTO queryDTO, HttpServletResponse response) {
        queryDTO.setKeyword(normalizeKeyword(queryDTO.getKeyword()));
        List<List<String>> rows = buildIssuedItemExportRows(queryDTO);
        writeCsv(response, "issued_items_filtered.csv", Arrays.asList(
                "admissionNo", "studentNo", "name", "itemCode", "itemName", "needIdentifier", "itemIdentifier",
                "issueStatus", "issueTime", "receiveConfirmTime", "recommendedIdentifier"
        ), rows);
    }

    /**
     * 导出操作日志为 CSV
     * <p>使用流式写入 HttpServletResponse</p>
     */
    @Override
    public void exportOperationLogs(OperationLogQueryDTO queryDTO, HttpServletResponse response) {
        queryDTO.setKeyword(normalizeKeyword(queryDTO.getKeyword()));
        List<OperationLog> records = listOperationLogs(queryDTO);
        writeCsv(response, "operation_logs_filtered.csv", Arrays.asList(
                "operationTime", "operatorName", "operatorRole", "module", "operationType", "operationDesc", "requestUri", "result", "errorMessage"
        ), records.stream().map(item -> Arrays.asList(
                valueOf(item.getOperationTime()), valueOf(item.getOperatorName()), valueOf(item.getOperatorRole()),
                valueOf(item.getModule()), valueOf(item.getOperationType()), valueOf(item.getOperationDesc()),
                valueOf(item.getRequestUri()), valueOf(item.getResult()), valueOf(item.getErrorMessage())
        )).collect(Collectors.toList()));
    }

    /**
     * 导入学生（CSV 导入的核心方法）
     * <p>逐行解析校验 -> 收集错误行 -> 成功行分批事务创建</p>
     * <p>处理录取编号、学号、身份证号、登录账号的唯一性校验</p>
     * <p>为每位新生创建：sys_user -> student -> student_detail -> checkin_status -> student_material(N) -> item_issue_record(N)</p>
     */
    // KEYWORD: importStudents CSV导入 逐行解析 事务 TransactionTemplate 错误收集 import_error_record
    @Override
    public ImportBatchResultVO importStudents(MultipartFile file, Long operatorId, String operatorName, String operatorRole) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "导入文件不能为空");
        }
        ImportBatch batch = new ImportBatch();
        batch.setBatchNo("IMP" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT));
        batch.setFileName(file.getOriginalFilename());
        batch.setImportType("STUDENT");
        batch.setOperatorId(operatorId);
        batch.setImportTime(LocalDateTime.now());
        batch.setStatus("PROCESSING");
        importBatchService.save(batch);

        List<Map<String, String>> rows;
        try {
            rows = parseCsv(file);
        } catch (RuntimeException exception) {
            batch.setStatus("FAILED");
            batch.setRemark(exception.getMessage());
            batch.setTotalCount(0);
            batch.setSuccessCount(0);
            batch.setFailCount(0);
            importBatchService.updateById(batch);
            throw exception;
        }
        int totalCount = rows.size();
        int successCount = 0;
        int failCount = 0;
        List<ImportErrorRecord> errorRecords = new ArrayList<>();
        int rowNo = 2;
        for (Map<String, String> row : rows) {
            try {
                final Long finalBatchId = batch.getId();
                final AdminStudentCreateDTO dto = convertImportRow(row);
                transactionTemplate.executeWithoutResult(status -> createStudentInternal(dto, finalBatchId));
                successCount++;
            } catch (Exception exception) {
                failCount++;
                ImportErrorRecord errorRecord = new ImportErrorRecord();
                errorRecord.setBatchId(batch.getId());
                errorRecord.setRowNo(rowNo);
                errorRecord.setErrorField(resolveImportErrorField(exception));
                errorRecord.setErrorMessage(resolveImportErrorMessage(exception));
                errorRecord.setRawData(buildImportRawData(row, errorRecord.getErrorField()));
                errorRecords.add(errorRecord);
            }
            rowNo++;
        }
        if (!errorRecords.isEmpty()) {
            importErrorRecordService.saveBatch(errorRecords);
        }
        batch.setTotalCount(totalCount);
        batch.setSuccessCount(successCount);
        batch.setFailCount(failCount);
        batch.setStatus(failCount == 0 ? "SUCCESS" : (successCount == 0 ? "FAILED" : "PARTIAL_SUCCESS"));
        importBatchService.updateById(batch);

        operationLogHelper.log("IMPORT", "IMPORT_STUDENT", "导入学生基础信息",
                batch.getId(), "import_batch", operatorId, operatorName, operatorRole);
        return ImportBatchResultVO.builder()
                .batchId(batch.getId())
                .batchNo(batch.getBatchNo())
                .status(batch.getStatus())
                .totalCount(totalCount)
                .successCount(successCount)
                .failCount(failCount)
                .build();
    }

    /**
     * 重建发放事项编号
     * <p>数据维护工具，用于全量重建学生的录取编号(admissionNo)和学号(studentNo)</p>
     * <p>按入学年份、学院分组，依次生成标准格式的编号</p>
     * <p>如果用户的登录账号与旧录取编号一致，同步更新 username</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer rebuildIdentifiers(Long operatorId, String operatorName, String operatorRole) {
        List<Student> students = studentService.list(new LambdaQueryWrapper<Student>()
                .orderByAsc(Student::getEnrollmentYear)
                .orderByAsc(Student::getCollegeId)
                .orderByAsc(Student::getId));
        if (students.isEmpty()) {
            return 0;
        }

        Map<Long, College> collegeMap = collegeService.listByIds(students.stream()
                        .map(Student::getCollegeId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(College::getId, item -> item));
        Map<Long, SysUser> userMap = sysUserService.listByIds(students.stream()
                        .map(Student::getUserId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(SysUser::getId, item -> item));

        Map<Integer, Integer> admissionSerialMap = new HashMap<>();
        Map<String, Integer> studentSerialMap = new HashMap<>();
        List<IdentifierRebuildPlan> plans = new ArrayList<>();
        for (Student student : students) {
            College college = collegeMap.get(student.getCollegeId());
            if (college == null) {
                throw new BusinessException(ResultCode.VALIDATION_ERROR, "学生所属学院不存在，无法重建编号: " + student.getName());
            }
            String prefix = normalizeStudentNoPrefix(college.getStudentNoPrefix(), college.getCollegeName());
            int admissionSerial = admissionSerialMap.merge(student.getEnrollmentYear(), 1, Integer::sum);
            int studentSerial = studentSerialMap.merge(student.getEnrollmentYear() + "-" + student.getCollegeId(), 1, Integer::sum);
            String expectedAdmissionNo = formatAdmissionNo(student.getEnrollmentYear(), admissionSerial);
            String expectedStudentNo = formatStudentNo(student.getEnrollmentYear(), prefix, studentSerial);
            SysUser user = userMap.get(student.getUserId());
            boolean syncUsername = user != null && Objects.equals(trimToNull(user.getUsername()), trimToNull(student.getAdmissionNo()));
            plans.add(new IdentifierRebuildPlan(student, user, expectedAdmissionNo, expectedStudentNo, syncUsername));
        }

        validateIdentifierRebuildPlans(plans);

        int updatedCount = 0;
        for (IdentifierRebuildPlan plan : plans) {
            boolean studentChanged = false;
            Student student = plan.getStudent();
            if (!Objects.equals(plan.getExpectedAdmissionNo(), student.getAdmissionNo())) {
                student.setAdmissionNo(plan.getExpectedAdmissionNo());
                studentChanged = true;
            }
            if (!Objects.equals(plan.getExpectedStudentNo(), student.getStudentNo())) {
                student.setStudentNo(plan.getExpectedStudentNo());
                studentChanged = true;
            }
            if (studentChanged) {
                studentService.updateById(student);
                updatedCount++;
            }
            if (plan.isSyncUsername()) {
                SysUser user = plan.getUser();
                if (user != null && !Objects.equals(plan.getExpectedAdmissionNo(), user.getUsername())) {
                    user.setUsername(plan.getExpectedAdmissionNo());
                    sysUserService.updateById(user);
                }
            }
        }

        operationLogHelper.log("STUDENT", "REBUILD_IDENTIFIERS", "管理员全量重建学生录取编号与学号",
                null, "student", operatorId, operatorName, operatorRole);
        return updatedCount;
    }

    /**
     * 重建学号
     * <p>数据维护工具，委托给 {@link #rebuildIdentifiers} 实现</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer rebuildStudentNos(Long operatorId, String operatorName, String operatorRole) {
        return rebuildIdentifiers(operatorId, operatorName, operatorRole);
    }

    @Override
    public PageResult<ImportBatch> getImportBatches(ImportBatchQueryDTO queryDTO) {
        queryDTO.setKeyword(normalizeKeyword(queryDTO.getKeyword()));
        LambdaQueryWrapper<ImportBatch> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(item -> item.like(ImportBatch::getBatchNo, queryDTO.getKeyword())
                    .or().like(ImportBatch::getFileName, queryDTO.getKeyword()));
        }
        if (StringUtils.hasText(queryDTO.getStatus())) {
            wrapper.eq(ImportBatch::getStatus, queryDTO.getStatus());
        }
        applyImportBatchSorting(wrapper, queryDTO);
        Page<ImportBatch> page = importBatchService.page(new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()), wrapper);
        List<ImportBatch> records = sanitizeImportBatchTimes(page.getRecords(), queryDTO);
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), records);
    }

    @Override
    public List<ImportErrorDetailVO> getImportErrors(Long batchId) {
        return importErrorRecordService.list(new LambdaQueryWrapper<ImportErrorRecord>()
                .eq(ImportErrorRecord::getBatchId, batchId)
                .orderByAsc(ImportErrorRecord::getRowNo))
                .stream()
                .map(this::buildImportErrorDetail)
                .collect(Collectors.toList());
    }

    @Override
    public PageResult<OperationLog> getOperationLogs(OperationLogQueryDTO queryDTO) {
        queryDTO.setKeyword(normalizeKeyword(queryDTO.getKeyword()));
        LambdaQueryWrapper<OperationLog> wrapper = buildOperationLogQuery(queryDTO);
        Page<OperationLog> page = operationLogService.page(new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()), wrapper);
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords());
    }

    @Override
    public AdminBaseOptionsVO getBaseOptions() {
        AdminBaseOptionsVO vo = new AdminBaseOptionsVO();
        vo.setColleges(collegeService.list(activeWrapper(College::getStatus)));
        vo.setMajors(majorService.list(activeWrapper(Major::getStatus)));
        vo.setClasses(classInfoService.list(activeWrapper(ClassInfo::getStatus)));
        vo.setDormBuildings(dormBuildingService.list(activeWrapper(DormBuilding::getStatus)));
        vo.setDormRooms(dormRoomService.list(activeWrapper(DormRoom::getStatus)));
        vo.setMaterialTypes(materialTypeService.list(activeWrapper(MaterialType::getStatus)));
        vo.setIssuedItemTypes(issuedItemTypeService.list(activeWrapper(IssuedItemType::getStatus)));
        return vo;
    }

    @Override
    public PageResult<College> getColleges(BaseDataQueryDTO queryDTO) {
        queryDTO.setKeyword(normalizeKeyword(queryDTO.getKeyword()));
        LambdaQueryWrapper<College> wrapper = new LambdaQueryWrapper<College>()
                .orderByAsc(College::getId);
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(item -> item.like(College::getCollegeCode, queryDTO.getKeyword())
                    .or().like(College::getCollegeName, queryDTO.getKeyword()));
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(College::getStatus, queryDTO.getStatus());
        }
        Page<College> page = collegeService.page(new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()), wrapper);
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords());
    }

    /**
     * 创建学院
     * <p>college 的 studentNoPrefix 用于派生学号，需保证唯一性</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createCollege(CollegeSaveDTO dto) {
        ensureCollegeUnique(null, dto.getCollegeCode(), dto.getCollegeName(), dto.getStudentNoPrefix());
        College entity = new College();
        BeanUtils.copyProperties(dto, entity);
        entity.setStudentNoPrefix(dto.getStudentNoPrefix().trim());
        entity.setStatus(defaultStatus(dto.getStatus()));
        collegeService.save(entity);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCollege(Long id, CollegeSaveDTO dto) {
        College entity = getCollege(id);
        ensureCollegeUnique(id, dto.getCollegeCode(), dto.getCollegeName(), dto.getStudentNoPrefix());
        BeanUtils.copyProperties(dto, entity);
        entity.setStudentNoPrefix(dto.getStudentNoPrefix().trim());
        entity.setStatus(defaultStatus(dto.getStatus()));
        collegeService.updateById(entity);
    }

    @Override
    public PageResult<MajorManageVO> getMajors(MajorQueryDTO queryDTO) {
        queryDTO.setKeyword(normalizeKeyword(queryDTO.getKeyword()));
        LambdaQueryWrapper<Major> wrapper = new LambdaQueryWrapper<Major>()
                .orderByAsc(Major::getId);
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(item -> item.like(Major::getMajorCode, queryDTO.getKeyword())
                    .or().like(Major::getMajorName, queryDTO.getKeyword()));
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(Major::getStatus, queryDTO.getStatus());
        }
        if (queryDTO.getCollegeId() != null) {
            wrapper.eq(Major::getCollegeId, queryDTO.getCollegeId());
        }
        Page<Major> page = majorService.page(new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()), wrapper);
        Map<Long, String> collegeNames = collegeService.listByIds(page.getRecords().stream().map(Major::getCollegeId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(College::getId, College::getCollegeName));
        List<MajorManageVO> records = page.getRecords().stream().map(item -> {
            MajorManageVO vo = new MajorManageVO();
            BeanUtils.copyProperties(item, vo);
            vo.setCollegeName(collegeNames.get(item.getCollegeId()));
            return vo;
        }).collect(Collectors.toList());
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), records);
    }

    /**
     * 创建专业
     * <p>@Transactional 保护单次写入，保证专业编码唯一</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createMajor(MajorSaveDTO dto) {
        normalizeMajorSaveDTO(dto);
        getCollege(dto.getCollegeId());
        ensureMajorUnique(null, dto.getMajorCode(), dto.getMajorName(), dto.getDegreeType());
        Major entity = new Major();
        BeanUtils.copyProperties(dto, entity);
        entity.setStatus(defaultStatus(dto.getStatus()));
        if (entity.getSchoolYears() == null) {
            entity.setSchoolYears(4);
        }
        majorService.save(entity);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMajor(Long id, MajorSaveDTO dto) {
        Major entity = getMajor(id);
        normalizeMajorSaveDTO(dto);
        getCollege(dto.getCollegeId());
        ensureMajorUnique(id, dto.getMajorCode(), dto.getMajorName(), dto.getDegreeType());
        BeanUtils.copyProperties(dto, entity);
        entity.setStatus(defaultStatus(dto.getStatus()));
        if (entity.getSchoolYears() == null) {
            entity.setSchoolYears(4);
        }
        majorService.updateById(entity);
    }

    @Override
    public PageResult<ClassInfoManageVO> getClasses(ClassInfoQueryDTO queryDTO) {
        queryDTO.setKeyword(normalizeKeyword(queryDTO.getKeyword()));
        LambdaQueryWrapper<ClassInfo> wrapper = new LambdaQueryWrapper<ClassInfo>()
                .orderByAsc(ClassInfo::getId);
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(item -> item.like(ClassInfo::getClassCode, queryDTO.getKeyword())
                    .or().like(ClassInfo::getClassName, queryDTO.getKeyword()));
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(ClassInfo::getStatus, queryDTO.getStatus());
        }
        if (queryDTO.getCollegeId() != null) {
            wrapper.eq(ClassInfo::getCollegeId, queryDTO.getCollegeId());
        }
        if (queryDTO.getMajorId() != null) {
            wrapper.eq(ClassInfo::getMajorId, queryDTO.getMajorId());
        }
        if (queryDTO.getEnrollmentYear() != null) {
            wrapper.eq(ClassInfo::getEnrollmentYear, queryDTO.getEnrollmentYear());
        }
        Page<ClassInfo> page = classInfoService.page(new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()), wrapper);
        Map<Long, String> collegeNames = collegeService.listByIds(page.getRecords().stream().map(ClassInfo::getCollegeId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(College::getId, College::getCollegeName));
        Map<Long, String> majorNames = majorService.listByIds(page.getRecords().stream().map(ClassInfo::getMajorId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Major::getId, Major::getMajorName));
        List<ClassInfoManageVO> records = page.getRecords().stream().map(item -> {
            ClassInfoManageVO vo = new ClassInfoManageVO();
            BeanUtils.copyProperties(item, vo);
            vo.setCollegeName(collegeNames.get(item.getCollegeId()));
            vo.setMajorName(majorNames.get(item.getMajorId()));
            return vo;
        }).collect(Collectors.toList());
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), records);
    }

    /**
     * 创建班级
     * <p>@Transactional 保护单次写入，保证班级编码唯一</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createClass(ClassInfoSaveDTO dto) {
        getCollege(dto.getCollegeId());
        getMajor(dto.getMajorId());
        ensureClassUnique(null, dto.getClassCode());
        ClassInfo entity = new ClassInfo();
        BeanUtils.copyProperties(dto, entity);
        entity.setStatus(defaultStatus(dto.getStatus()));
        classInfoService.save(entity);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateClass(Long id, ClassInfoSaveDTO dto) {
        ClassInfo entity = getClassInfo(id);
        getCollege(dto.getCollegeId());
        getMajor(dto.getMajorId());
        ensureClassUnique(id, dto.getClassCode());
        BeanUtils.copyProperties(dto, entity);
        entity.setStatus(defaultStatus(dto.getStatus()));
        classInfoService.updateById(entity);
    }

    @Override
    public PageResult<DormRoomManageVO> getDormRooms(DormRoomQueryDTO queryDTO) {
        queryDTO.setKeyword(normalizeKeyword(queryDTO.getKeyword()));
        LambdaQueryWrapper<DormRoom> wrapper = new LambdaQueryWrapper<DormRoom>()
                .orderByAsc(DormRoom::getId);
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.like(DormRoom::getRoomNo, queryDTO.getKeyword());
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(DormRoom::getStatus, queryDTO.getStatus());
        }
        if (queryDTO.getBuildingId() != null) {
            wrapper.eq(DormRoom::getBuildingId, queryDTO.getBuildingId());
        }
        Page<DormRoom> page = dormRoomService.page(new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()), wrapper);
        Map<Long, DormBuilding> buildingMap = dormBuildingService.listByIds(page.getRecords().stream().map(DormRoom::getBuildingId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(DormBuilding::getId, item -> item));
        List<DormRoomManageVO> records = page.getRecords().stream().map(item -> {
            DormRoomManageVO vo = new DormRoomManageVO();
            BeanUtils.copyProperties(item, vo);
            DormBuilding building = buildingMap.get(item.getBuildingId());
            if (building != null) {
                vo.setBuildingName(building.getBuildingName());
                vo.setCampus(building.getCampus());
            }
            return vo;
        }).collect(Collectors.toList());
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), records);
    }

    /**
     * 创建宿舍房间
     * <p>@Transactional 保护单次写入，保证同一宿舍楼下房间号唯一</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createDormRoom(DormRoomSaveDTO dto) {
        getDormBuilding(dto.getBuildingId());
        ensureDormRoomUnique(null, dto.getBuildingId(), dto.getRoomNo());
        DormRoom entity = new DormRoom();
        BeanUtils.copyProperties(dto, entity);
        entity.setStatus(defaultStatus(dto.getStatus()));
        if (entity.getCapacity() == null) {
            entity.setCapacity(4);
        }
        dormRoomService.save(entity);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDormRoom(Long id, DormRoomSaveDTO dto) {
        DormRoom entity = getDormRoom(id);
        getDormBuilding(dto.getBuildingId());
        ensureDormRoomUnique(id, dto.getBuildingId(), dto.getRoomNo());
        BeanUtils.copyProperties(dto, entity);
        entity.setStatus(defaultStatus(dto.getStatus()));
        if (entity.getCapacity() == null) {
            entity.setCapacity(4);
        }
        dormRoomService.updateById(entity);
    }

    @Override
    public PageResult<MaterialType> getMaterialTypes(BaseDataQueryDTO queryDTO) {
        queryDTO.setKeyword(normalizeKeyword(queryDTO.getKeyword()));
        LambdaQueryWrapper<MaterialType> wrapper = new LambdaQueryWrapper<MaterialType>()
                .orderByAsc(MaterialType::getSortOrder)
                .orderByAsc(MaterialType::getId);
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(item -> item.like(MaterialType::getMaterialCode, queryDTO.getKeyword())
                    .or().like(MaterialType::getMaterialName, queryDTO.getKeyword()));
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(MaterialType::getStatus, queryDTO.getStatus());
        }
        Page<MaterialType> page = materialTypeService.page(new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()), wrapper);
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords());
    }

    /**
     * 创建材料类型
     * <p>@Transactional 保护单次写入，保证材料编码唯一</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createMaterialType(MaterialTypeSaveDTO dto) {
        ensureMaterialTypeUnique(null, dto.getMaterialCode());
        MaterialType entity = new MaterialType();
        BeanUtils.copyProperties(dto, entity);
        entity.setStatus(defaultStatus(dto.getStatus()));
        if (entity.getDefaultRequired() == null) {
            entity.setDefaultRequired(1);
        }
        if (entity.getNeedFile() == null) {
            entity.setNeedFile(0);
        }
        if (entity.getSortOrder() == null) {
            entity.setSortOrder(0);
        }
        materialTypeService.save(entity);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMaterialType(Long id, MaterialTypeSaveDTO dto) {
        MaterialType entity = getMaterialType(id);
        ensureMaterialTypeUnique(id, dto.getMaterialCode());
        BeanUtils.copyProperties(dto, entity);
        entity.setStatus(defaultStatus(dto.getStatus()));
        if (entity.getDefaultRequired() == null) {
            entity.setDefaultRequired(1);
        }
        if (entity.getNeedFile() == null) {
            entity.setNeedFile(0);
        }
        if (entity.getSortOrder() == null) {
            entity.setSortOrder(0);
        }
        materialTypeService.updateById(entity);
    }

    @Override
    public PageResult<IssuedItemType> getIssuedItemTypes(BaseDataQueryDTO queryDTO) {
        queryDTO.setKeyword(normalizeKeyword(queryDTO.getKeyword()));
        LambdaQueryWrapper<IssuedItemType> wrapper = new LambdaQueryWrapper<IssuedItemType>()
                .orderByAsc(IssuedItemType::getSortOrder)
                .orderByAsc(IssuedItemType::getId);
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(item -> item.like(IssuedItemType::getItemCode, queryDTO.getKeyword())
                    .or().like(IssuedItemType::getItemName, queryDTO.getKeyword()));
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(IssuedItemType::getStatus, queryDTO.getStatus());
        }
        Page<IssuedItemType> page = issuedItemTypeService.page(new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()), wrapper);
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords());
    }

    /**
     * 创建发放事项类型
     * <p>@Transactional 保护单次写入，保证事项编码唯一</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createIssuedItemType(IssuedItemTypeSaveDTO dto) {
        ensureIssuedItemTypeUnique(null, dto.getItemCode());
        IssuedItemType entity = new IssuedItemType();
        BeanUtils.copyProperties(dto, entity);
        entity.setStatus(defaultStatus(dto.getStatus()));
        if (entity.getDefaultRequired() == null) {
            entity.setDefaultRequired(1);
        }
        if (entity.getNeedIdentifier() == null) {
            entity.setNeedIdentifier(0);
        }
        if (entity.getSortOrder() == null) {
            entity.setSortOrder(0);
        }
        issuedItemTypeService.save(entity);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateIssuedItemType(Long id, IssuedItemTypeSaveDTO dto) {
        IssuedItemType entity = getIssuedItemType(id);
        ensureIssuedItemTypeUnique(id, dto.getItemCode());
        BeanUtils.copyProperties(dto, entity);
        entity.setStatus(defaultStatus(dto.getStatus()));
        if (entity.getDefaultRequired() == null) {
            entity.setDefaultRequired(1);
        }
        if (entity.getNeedIdentifier() == null) {
            entity.setNeedIdentifier(0);
        }
        if (entity.getSortOrder() == null) {
            entity.setSortOrder(0);
        }
        issuedItemTypeService.updateById(entity);
    }

    @Override
    public PageResult<UserManageVO> getUsers(UserQueryDTO queryDTO) {
        queryDTO.setKeyword(normalizeFuzzyKeyword(queryDTO.getKeyword()));
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .orderByAsc(SysUser::getId);
        List<Long> matchedStudentUserIds = findMatchedStudentUserIds(queryDTO.getKeyword());
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(item -> {
                item.like(SysUser::getUsername, queryDTO.getKeyword())
                        .or().like(SysUser::getRealName, queryDTO.getKeyword());
                if (!matchedStudentUserIds.isEmpty()) {
                    item.or().in(SysUser::getId, matchedStudentUserIds);
                }
            });
        }
        if (StringUtils.hasText(queryDTO.getRole())) {
            wrapper.eq(SysUser::getRole, queryDTO.getRole());
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(SysUser::getStatus, queryDTO.getStatus());
        }
        Page<SysUser> page = sysUserService.page(new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()), wrapper);
        Map<Long, Student> studentByUserId = loadStudentByUserId(page.getRecords());
        Map<Long, CheckinStatus> checkinStatusByStudentId = loadCheckinStatusByStudentId(studentByUserId.values());
        List<UserManageVO> records = page.getRecords().stream().map(item -> {
            UserManageVO vo = new UserManageVO();
            BeanUtils.copyProperties(item, vo);
            Student student = studentByUserId.get(item.getId());
            if (student != null) {
                applyStudentUserLifecycle(vo, item, student, checkinStatusByStudentId.get(student.getId()));
            }
            return vo;
        }).collect(Collectors.toList());
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), records);
    }

    /**
     * 创建用户（管理员或辅导员账号）
     * <p>密码使用 BCrypt 加密，初始默认密码为 "123456"</p>
     * <p>如果角色是辅导员(COUNSELOR)，同时创建 counselor 记录</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createUser(AdminUserCreateDTO dto) {
        ensureManageableRole(dto.getRole());
        ensureUsernameAvailable(dto.getUsername().trim(), null, null);

        SysUser user = new SysUser();
        user.setUsername(dto.getUsername().trim());
        user.setPasswordHash(passwordEncoder.encode(DEFAULT_PASSWORD));
        user.setRealName(dto.getRealName());
        user.setRole(dto.getRole());
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        user.setStatus(defaultStatus(dto.getStatus()));
        user.setRemark(dto.getRemark());
        sysUserService.save(user);

        if ("COUNSELOR".equals(dto.getRole())) {
            Counselor counselor = new Counselor();
            counselor.setUserId(user.getId());
            counselor.setCounselorNo(generateCounselorNo());
            counselor.setName(dto.getRealName());
            counselor.setPhone(dto.getPhone());
            counselor.setEmail(dto.getEmail());
            counselor.setStatus(defaultStatus(dto.getStatus()));
            counselor.setRemark(dto.getRemark());
            counselorService.save(counselor);
        }
        return user.getId();
    }

    /**
     * 编辑用户信息
     * <p>学生账号在用户管理页仅允许修改登录账号；辅导员账号同步更新 counselor 记录</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUser(Long userId, AdminUserUpdateDTO dto) {
        SysUser user = getUser(userId);
        String username = dto.getUsername().trim();
        if ("STUDENT".equals(user.getRole())) {
            Student student = studentService.getOne(new LambdaQueryWrapper<Student>()
                    .eq(Student::getUserId, userId)
                    .last("LIMIT 1"));
            ensureUsernameAvailable(username, userId, student == null ? null : student.getId());
            user.setUsername(username);
            sysUserService.updateById(user);
            return;
        }

        ensureManageableRole(user.getRole());
        ensureUsernameAvailable(username, userId, null);

        user.setUsername(username);
        user.setRealName(dto.getRealName());
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        user.setStatus(defaultStatus(dto.getStatus()));
        user.setRemark(dto.getRemark());
        sysUserService.updateById(user);

        if ("COUNSELOR".equals(user.getRole())) {
            Counselor counselor = counselorService.getOne(new LambdaQueryWrapper<Counselor>()
                    .eq(Counselor::getUserId, userId)
                    .last("LIMIT 1"));
            if (counselor == null) {
                counselor = new Counselor();
                counselor.setUserId(userId);
                counselor.setCounselorNo(generateCounselorNo());
            }
            counselor.setName(dto.getRealName());
            counselor.setPhone(dto.getPhone());
            counselor.setEmail(dto.getEmail());
            counselor.setStatus(defaultStatus(dto.getStatus()));
            counselor.setRemark(dto.getRemark());
            if (counselor.getId() == null) {
                counselorService.save(counselor);
            } else {
                counselorService.updateById(counselor);
            }
        }
    }

    /**
     * 启用用户
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enableUser(Long userId) {
        changeUserStatus(userId, 1);
    }

    /**
     * 禁用用户
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disableUser(Long userId) {
        assertStudentUserCanDisable(userId);
        changeUserStatus(userId, 0);
    }

    /**
     * 重置用户密码
     * <p>密码使用 BCrypt 加密，重置为默认密码 "123456"</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long userId) {
        SysUser user = getUser(userId);
        user.setPasswordHash(passwordEncoder.encode(DEFAULT_PASSWORD));
        sysUserService.updateById(user);
    }

    /**
     * 内部创建学生方法（在事务中执行）
     * <p>按顺序创建：sys_user -> student -> student_detail -> checkin_status -> student_material(多条) -> item_issue_record(多条)</p>
     */
    // KEYWORD: createStudentInternal 创建6张表 sys_user/student/student_detail/checkin_status/student_material/item_issue_record
    private Long createStudentInternal(AdminStudentCreateDTO dto, Long sourceBatchId) {
        dto.setAdmissionNo(dto.getAdmissionNo().trim());
        validateAdmissionNo(dto.getAdmissionNo(), dto.getEnrollmentYear(), "admissionNo");
        validateStudentReferences(dto.getCollegeId(), dto.getMajorId(), dto.getClassId(), dto.getEnrollmentYear(), dto.getDormBuildingId(), dto.getDormRoomId());
        dto.setStudentNo(generateStudentNo(dto.getEnrollmentYear(), dto.getCollegeId()));
        validateStudentUnique(resolveStudentUsername(dto), dto.getAdmissionNo(), dto.getStudentNo(), dto.getIdCard(), null, null);

        SysUser user = new SysUser();
        user.setUsername(resolveStudentUsername(dto));
        user.setPasswordHash(passwordEncoder.encode(DEFAULT_PASSWORD));
        user.setRealName(dto.getName());
        user.setRole("STUDENT");
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        user.setStatus(defaultStatus(dto.getStatus()));
        user.setRemark(dto.getRemark());
        sysUserService.save(user);

        Student student = new Student();
        copyStudentFields(student, dto);
        student.setUserId(user.getId());
        student.setSourceBatchId(sourceBatchId);
        student.setStatus(defaultStatus(dto.getStatus()));
        studentService.save(student);

        StudentDetail detail = new StudentDetail();
        detail.setStudentId(student.getId());
        copyDetailFields(detail, dto);
        detail.setFillStatus(calculateFillStatus(dto));
        detail.setSubmitTime(detail.getFillStatus() == 1 ? LocalDateTime.now() : null);
        studentDetailService.save(detail);

        CheckinStatus checkinStatus = new CheckinStatus();
        checkinStatus.setStudentId(student.getId());
        checkinStatus.setInfoCompleted(detail.getFillStatus());
        checkinStatus.setInfoCompletedTime(detail.getFillStatus() == 1 ? LocalDateTime.now() : null);
        checkinStatus.setMaterialCompleted(0);
        checkinStatus.setPaid(0);
        checkinStatus.setRegistered(0);
        checkinStatus.setItemsIssued(0);
        checkinStatus.setFinalChecked(0);
        checkinStatus.setAbnormalFlag(0);
        checkinStatus.setCurrentStep(detail.getFillStatus() == 1 ? CheckinStepConstants.INFO_COMPLETED : CheckinStepConstants.NOT_STARTED);
        checkinStatusService.save(checkinStatus);

        List<MaterialType> materialTypes = materialTypeService.list(activeWrapper(MaterialType::getStatus));
        List<StudentMaterial> materials = new ArrayList<>();
        for (MaterialType materialType : materialTypes) {
            StudentMaterial item = new StudentMaterial();
            item.setStudentId(student.getId());
            item.setMaterialTypeId(materialType.getId());
            item.setRequiredFlag(materialType.getDefaultRequired());
            item.setSubmitMode(materialType.getSubmitMode());
            item.setMaterialStatus("PENDING");
            materials.add(item);
        }
        if (!materials.isEmpty()) {
            studentMaterialService.saveBatch(materials);
        }

        List<IssuedItemType> issuedItemTypes = issuedItemTypeService.list(activeWrapper(IssuedItemType::getStatus));
        List<ItemIssueRecord> issueRecords = new ArrayList<>();
        for (IssuedItemType itemType : issuedItemTypes) {
            if ("STUDENT_NO".equals(itemType.getItemCode())) {
                continue;
            }
            ItemIssueRecord item = new ItemIssueRecord();
            item.setStudentId(student.getId());
            item.setItemTypeId(itemType.getId());
            item.setIssueStatus(IssueStatusConstants.PENDING);
            issueRecords.add(item);
        }
        if (!issueRecords.isEmpty()) {
            itemIssueRecordService.saveBatch(issueRecords);
        }
        return student.getId();
    }

    /**
     * 变更学生状态（启用/禁用）
     * <p>同步更新 student 和 sys_user 两张表</p>
     */
    private void changeStudentStatus(Long studentId, int status) {
        Student student = getStudent(studentId);
        SysUser user = getUser(student.getUserId());
        student.setStatus(status);
        user.setStatus(status);
        studentService.updateById(student);
        sysUserService.updateById(user);
    }

    /**
     * 变更用户状态（启用/禁用）
     * <p>同步更新 sys_user 和 student（如果有对应学生记录）</p>
     */
    private void changeUserStatus(Long userId, int status) {
        SysUser user = getUser(userId);
        user.setStatus(status);
        sysUserService.updateById(user);

        Student student = studentService.getOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getUserId, userId)
                .last("LIMIT 1"));
        if (student != null) {
            student.setStatus(status);
            studentService.updateById(student);
        }
    }

    private List<Long> findMatchedStudentUserIds(String keyword) {
        String normalizedKeyword = normalizeFuzzyKeyword(keyword);
        if (!StringUtils.hasText(normalizedKeyword)) {
            return Collections.emptyList();
        }
        return studentService.list(new LambdaQueryWrapper<Student>()
                        .and(item -> item.like(Student::getAdmissionNo, normalizedKeyword)
                                .or().like(Student::getStudentNo, normalizedKeyword)
                                .or().like(Student::getName, normalizedKeyword)))
                .stream()
                .map(Student::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    private String normalizeKeyword(String keyword) {
        return StringUtils.hasText(keyword) ? keyword.trim() : null;
    }

    private String normalizeFuzzyKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return null;
        }
        String compact = keyword.replaceAll("\\s+", "");
        return StringUtils.hasText(compact) ? compact : null;
    }

    private Map<Long, Student> loadStudentByUserId(List<SysUser> users) {
        List<Long> userIds = users.stream()
                .map(SysUser::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return studentService.list(new LambdaQueryWrapper<Student>().in(Student::getUserId, userIds))
                .stream()
                .collect(Collectors.toMap(Student::getUserId, item -> item, (left, right) -> left));
    }

    private Map<Long, CheckinStatus> loadCheckinStatusByStudentId(java.util.Collection<Student> students) {
        List<Long> studentIds = students.stream()
                .map(Student::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (studentIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return checkinStatusService.list(new LambdaQueryWrapper<CheckinStatus>()
                        .in(CheckinStatus::getStudentId, studentIds))
                .stream()
                .collect(Collectors.toMap(CheckinStatus::getStudentId, item -> item, (left, right) -> left));
    }

    private void applyStudentUserLifecycle(UserManageVO vo, SysUser user, Student student, CheckinStatus checkinStatus) {
        vo.setAdmissionNo(student.getAdmissionNo());
        vo.setStudentNo(student.getStudentNo());
        vo.setActivationState(resolveStudentActivationState(user, student));
        vo.setCurrentStep(checkinStatus == null ? null : checkinStatus.getCurrentStep());
        boolean canDisable = STUDENT_ACTIVATION_STATE_ACTIVATED.equals(vo.getActivationState());
        vo.setCanDisable(canDisable);
        vo.setDisableReason(canDisable ? "已激活，可禁用" : STUDENT_DISABLE_REASON_NOT_ACTIVATED);
    }

    private String resolveStudentActivationState(SysUser user, Student student) {
        return isStudentActivated(user, student)
                ? STUDENT_ACTIVATION_STATE_ACTIVATED
                : STUDENT_ACTIVATION_STATE_NOT_ACTIVATED;
    }

    private boolean isStudentActivated(SysUser user, Student student) {
        return user != null
                && student != null
                && StringUtils.hasText(user.getUsername())
                && !Objects.equals(user.getUsername(), student.getAdmissionNo());
    }

    private void assertStudentUserCanDisable(Long userId) {
        SysUser user = getUser(userId);
        if (!"STUDENT".equals(user.getRole())) {
            return;
        }
        Student student = studentService.getOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getUserId, userId)
                .last("LIMIT 1"));
        if (student == null) {
            return;
        }
        if (!isStudentActivated(user, student)) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, STUDENT_DISABLE_REASON_NOT_ACTIVATED);
        }
    }

    /**
     * 验证学生引用的基础数据关系
     * <p>学院、专业、班级、宿舍楼、宿舍房间之间的关联关系校验</p>
     * <p>确保专业属于学院、班级属于学院+专业+入学年份、房间属于宿舍楼</p>
     */
    private void validateStudentReferences(Long collegeId,
                                           Long majorId,
                                           Long classId,
                                           Integer enrollmentYear,
                                           Long dormBuildingId,
                                           Long dormRoomId) {
        getCollege(collegeId);
        Major major = getMajor(majorId);
        if (!Objects.equals(major.getCollegeId(), collegeId)) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "所选专业不属于当前学院");
        }
        ClassInfo classInfo = getClassInfo(classId);
        if (!Objects.equals(classInfo.getCollegeId(), collegeId)
                || !Objects.equals(classInfo.getMajorId(), majorId)
                || !Objects.equals(classInfo.getEnrollmentYear(), enrollmentYear)) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "所选班级与学院、专业或入学年份不匹配");
        }
        if (dormBuildingId != null) {
            getDormBuilding(dormBuildingId);
        }
        if (dormRoomId != null) {
            DormRoom dormRoom = getDormRoom(dormRoomId);
            if (dormBuildingId != null && !Objects.equals(dormRoom.getBuildingId(), dormBuildingId)) {
                throw new BusinessException(ResultCode.VALIDATION_ERROR, "所选宿舍房间与宿舍楼不匹配");
            }
        }
    }

    /**
     * 验证学生唯一性约束
     * <p>录取编号、学号、身份证号、登录账号均需全局唯一</p>
     */
    private void validateStudentUnique(String username, String admissionNo, String studentNo, String idCard, Long studentId, Long userId) {
        ensureStudentUnique(Student::getAdmissionNo, admissionNo, studentId, "admissionNo", "录取编号已存在：" + admissionNo);
        if (StringUtils.hasText(studentNo)) {
            ensureStudentUnique(Student::getStudentNo, studentNo, studentId, "studentNo", "学号已存在：" + studentNo);
        }
        ensureStudentUnique(Student::getIdCard, idCard, studentId, "idCard", "身份证号已存在");
        ensureUsernameAvailable(username, userId, studentId);
    }

    private <T> void ensureStudentUnique(com.baomidou.mybatisplus.core.toolkit.support.SFunction<Student, T> column, T value, Long excludeId) {
        ensureStudentUnique(column, value, excludeId, null, "学生信息存在重复值: " + value);
    }

    private <T> void ensureStudentUnique(com.baomidou.mybatisplus.core.toolkit.support.SFunction<Student, T> column,
                                         T value,
                                         Long excludeId,
                                         String errorField,
                                         String message) {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<Student>().eq(column, value);
        if (excludeId != null) {
            wrapper.ne(Student::getId, excludeId);
        }
        if (studentService.count(wrapper) > 0) {
            throwDuplicateValidation(errorField, message);
        }
    }

    /**
     * 确保登录账号可用
     * <p>检查 sys_user.username 唯一性，同时确保不与已有学生的录取编号或学号冲突</p>
     */
    private void ensureUsernameAvailable(String username, Long excludeUserId, Long excludeStudentId) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username);
        if (excludeUserId != null) {
            wrapper.ne(SysUser::getId, excludeUserId);
        }
        if (sysUserService.count(wrapper) > 0) {
            throwDuplicateValidation("username", "登录账号已存在：" + username);
        }
        ensureStudentLoginIdentifierConflict(Student::getAdmissionNo, username, excludeStudentId, "登录账号不能与其他学生录取编号重复");
        if (StringUtils.hasText(username)) {
            ensureStudentLoginIdentifierConflict(Student::getStudentNo, username, excludeStudentId, "登录账号不能与其他学生学号重复");
        }
    }

    private void ensureStudentLoginIdentifierConflict(com.baomidou.mybatisplus.core.toolkit.support.SFunction<Student, String> column,
                                                      String value,
                                                      Long excludeStudentId,
                                                      String message) {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<Student>().eq(column, value);
        if (excludeStudentId != null) {
            wrapper.ne(Student::getId, excludeStudentId);
        }
        if (studentService.count(wrapper) > 0) {
            throwDuplicateValidation("username", message + "：" + value);
        }
    }

    /**
     * 抛重复校验异常
     * <p>如果 errorField 不为空，抛出 ImportRowException（用于导入行级错误）；否则抛出 BusinessException</p>
     */
    private void throwDuplicateValidation(String errorField, String message) {
        if (StringUtils.hasText(errorField)) {
            throw new ImportRowException(errorField, message);
        }
        throw new BusinessException(ResultCode.VALIDATION_ERROR, message);
    }

    /**
     * 解析导入错误字段名
     */
    private String resolveImportErrorField(Exception exception) {
        if (exception instanceof ImportRowException) {
            return ((ImportRowException) exception).getErrorField();
        }
        return "row";
    }

    /**
     * 解析导入错误信息
     */
    private String resolveImportErrorMessage(Exception exception) {
        if (exception instanceof BusinessException) {
            return exception.getMessage();
        }
        return "导入失败：" + exception.getMessage();
    }

    private ImportErrorDetailVO buildImportErrorDetail(ImportErrorRecord record) {
        String errorType = resolveImportErrorType(record);
        return ImportErrorDetailVO.builder()
                .id(record.getId())
                .batchId(record.getBatchId())
                .rowNo(record.getRowNo())
                .rawData(record.getRawData())
                .errorField(record.getErrorField())
                .errorMessage(record.getErrorMessage())
                .errorType(errorType)
                .reasonExplanation(resolveImportReasonExplanation(record, errorType))
                .resolutionSuggestion(resolveImportResolutionSuggestion(record, errorType))
                .createTime(record.getCreateTime())
                .build();
    }

    private String resolveImportErrorType(ImportErrorRecord record) {
        String message = valueOf(record.getErrorMessage());
        if (message.contains("不能为空")) {
            return "必填缺失";
        }
        if (message.contains("格式错误")) {
            return "格式错误";
        }
        if (message.contains("不存在")) {
            return "基础数据不存在";
        }
        if (message.contains("不匹配")) {
            return "编码关系不匹配";
        }
        if (message.contains("已存在") || message.contains("重复") || message.contains("冲突")) {
            return "唯一性冲突";
        }
        if (message.contains("年份必须与入学年份一致")) {
            return "年份不一致";
        }
        return "业务校验失败";
    }

    private String resolveImportReasonExplanation(ImportErrorRecord record, String errorType) {
        String fieldLabel = importFieldLabel(record.getErrorField());
        switch (errorType) {
            case "必填缺失":
                return "这一行缺少系统建档所必需的字段，后端不会自动猜测或补默认值。";
            case "格式错误":
                return fieldLabel + " 的文本格式不符合系统约定，解析阶段就被拦截了。";
            case "基础数据不存在":
                return "这一行引用了当前运行库里不存在的基础数据，通常是学院、专业、班级或宿舍房间未配置。";
            case "编码关系不匹配":
                return "这一行里的编码各自存在，但它们之间的从属关系不成立，例如专业不属于该学院，或班级不属于该专业。";
            case "唯一性冲突":
                return "这一行命中了系统唯一约束，说明同样的业务标识已经被其他学生或账号占用。";
            case "年份不一致":
                return "录取编号里的年份片段必须和入学年份字段完全一致，系统会用它们共同生成身份编号。";
            default:
                return "这一行没有通过导入业务校验，需要结合错误信息和原始值一起排查。";
        }
    }

    private String resolveImportResolutionSuggestion(ImportErrorRecord record, String errorType) {
        String field = valueOf(record.getErrorField());
        switch (errorType) {
            case "必填缺失":
                return "补齐该字段后重新导入；优先对照系统模板检查是否漏填。";
            case "格式错误":
                if ("birthDate".equals(field)) {
                    return "请改成 yyyy-MM-dd，例如 2006-09-09。";
                }
                if ("dormRoomId".equals(field)) {
                    return "请填写纯数字房间 ID，而不是楼号或房间名。";
                }
                if ("admissionNo".equals(field)) {
                    return "请改成 ADM + 入学年份 + 4 位序号，例如 ADM20260009。";
                }
                return "请按模板要求修正该字段格式后重新导入。";
            case "基础数据不存在":
                if ("collegeCode".equals(field) || "majorCode".equals(field) || "classCode".equals(field) || "dormRoomId".equals(field)) {
                    return "先到基础数据管理里确认该编码或房间已创建，再重新导入。";
                }
                return "请先补齐相关基础数据，或改用当前系统中真实存在的编码。";
            case "编码关系不匹配":
                return "请把学院、专业、班级改成同一条真实链路上的组合，不要跨学院或跨专业混填。";
            case "唯一性冲突":
                if ("username".equals(field)) {
                    return "请换一个未被占用的登录账号；也要避免与已有学生的录取编号或学号重复。";
                }
                return "请检查该值是否已被历史学生占用，必要时换新编号或先清理旧数据。";
            case "年份不一致":
                return "请统一 admissionNo 与 enrollmentYear 的年份，例如 enrollmentYear=2026 时 admissionNo 必须是 ADM2026xxxx。";
            default:
                return "先根据错误信息修正该行，再单独重试导入；如果仍失败，再检查模板表头和基础数据。";
        }
    }

    /**
     * 构建导入原始数据摘要（用于错误记录）
     */
    private String buildImportRawData(Map<String, String> row, String errorField) {
        if (StringUtils.hasText(errorField) && row.containsKey(errorField)) {
            return truncateRawData(valueOf(row.get(errorField)));
        }
        if ("username".equals(errorField)) {
            return truncateRawData(valueOf(row.get("admissionNo")));
        }
        return truncateRawData(buildImportRowSummary(row));
    }

    /**
     * 构建导入行摘要（admissionNo、name、classCode、idCard）
     */
    private String buildImportRowSummary(Map<String, String> row) {
        List<String> keys = Arrays.asList("admissionNo", "name", "classCode", "idCard");
        return keys.stream()
                .filter(row::containsKey)
                .map(key -> importFieldLabel(key) + "=" + valueOf(row.get(key)))
                .collect(Collectors.joining(" | "));
    }

    /**
     * 截断原始数据（限制长度）
     */
    private String truncateRawData(String value) {
        String safe = value == null ? "" : value.replace("\n", " ").replace("\r", " ").trim();
        if (safe.length() <= IMPORT_RAW_DATA_LIMIT) {
            return safe;
        }
        return safe.substring(0, IMPORT_RAW_DATA_LIMIT) + "...";
    }

    /**
     * 获取导入字段的中文标签
     */
    private String importFieldLabel(String fieldName) {
        return IMPORT_FIELD_LABELS.getOrDefault(fieldName, fieldName);
    }

    /**
     * 标准化示例类型名称
     */
    private String normalizeSampleType(String type) {
        if (!StringUtils.hasText(type)) {
            return "sample";
        }
        return type.trim().toLowerCase(Locale.ROOT);
    }

    private List<List<String>> buildDynamicSampleRows() {
        return buildSampleRows(Arrays.asList(
                new SampleSeed("韩沐辰", "男", "CS", "SE", "SE2601", "1", "13800001301", "hanmuchen.dynamic@example.edu.cn", 8, 18),
                new SampleSeed("宋知夏", "女", "CS", "CS01", "CS2601", "3", "13800001302", "songzhixia.dynamic@example.edu.cn", 9, 11),
                new SampleSeed("乔雨桐", "女", "MGMT", "ACC", "ACC2601", "2", "13800001303", "qiaoyutong.dynamic@example.edu.cn", 10, 9)
        ));
    }

    private List<String> buildTemplateRow() {
        ClassInfo classInfo = classInfoService.list(new LambdaQueryWrapper<ClassInfo>()
                        .eq(ClassInfo::getStatus, 1)
                        .orderByAsc(ClassInfo::getEnrollmentYear)
                        .orderByAsc(ClassInfo::getId))
                .stream()
                .findFirst()
                .orElseThrow(() -> new BusinessException(ResultCode.VALIDATION_ERROR, "暂无可用班级数据，无法生成导入模板"));
        College college = getCollege(classInfo.getCollegeId());
        Major major = getMajor(classInfo.getMajorId());
        int year = classInfo.getEnrollmentYear();
        int serial = queryNextAdmissionSerialsByYear(Collections.singleton(year)).get(year);
        return Arrays.asList(
                formatAdmissionNo(year, serial),
                "示例学生",
                "男",
                String.format(Locale.ROOT, "%018d", queryNextIdCardNumber()),
                String.format(Locale.ROOT, "%04d-09-01", SAMPLE_BIRTH_YEAR),
                String.valueOf(year),
                college.getCollegeCode(),
                major.getMajorCode(),
                classInfo.getClassCode(),
                "",
                "普通本科",
                "ADMITTED",
                "13800001234",
                "demo@student.edu.cn"
        );
    }

    private List<List<String>> buildSampleRows(List<SampleSeed> seeds) {
        List<ClassInfo> classes = classInfoService.list(new LambdaQueryWrapper<ClassInfo>()
                .in(ClassInfo::getClassCode, seeds.stream().map(SampleSeed::getClassCode).collect(Collectors.toSet())));
        Map<String, ClassInfo> classMap = classes.stream().collect(Collectors.toMap(ClassInfo::getClassCode, item -> item));
        Map<Long, College> collegeMap = collegeService.listByIds(classes.stream().map(ClassInfo::getCollegeId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(College::getId, item -> item));
        Map<Long, Major> majorMap = majorService.listByIds(classes.stream().map(ClassInfo::getMajorId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(Major::getId, item -> item));
        Map<Integer, Integer> nextAdmissionSerialMap = queryNextAdmissionSerialsByYear(classes.stream()
                .map(ClassInfo::getEnrollmentYear)
                .collect(Collectors.toSet()));
        long nextIdCardNumber = queryNextIdCardNumber();
        List<List<String>> rows = new ArrayList<>();
        for (SampleSeed seed : seeds) {
            ClassInfo classInfo = classMap.get(seed.getClassCode());
            if (classInfo == null) {
                throw new BusinessException(ResultCode.VALIDATION_ERROR, "示例班级不存在：" + seed.getClassCode());
            }
            College college = collegeMap.get(classInfo.getCollegeId());
            Major major = majorMap.get(classInfo.getMajorId());
            if (college == null || major == null) {
                throw new BusinessException(ResultCode.VALIDATION_ERROR, "示例班级缺少关联学院或专业：" + seed.getClassCode());
            }
            if (!Objects.equals(seed.getCollegeCode(), college.getCollegeCode())
                    || !Objects.equals(seed.getMajorCode(), major.getMajorCode())) {
                throw new BusinessException(ResultCode.VALIDATION_ERROR, "示例班级与预设学院/专业编码不匹配：" + seed.getClassCode());
            }
            int enrollmentYear = classInfo.getEnrollmentYear();
            int serial = nextAdmissionSerialMap.get(enrollmentYear);
            nextAdmissionSerialMap.put(enrollmentYear, serial + 1);
            rows.add(Arrays.asList(
                    formatAdmissionNo(enrollmentYear, serial),
                    seed.getName(),
                    seed.getGender(),
                    String.format(Locale.ROOT, "%018d", nextIdCardNumber++),
                    String.format(Locale.ROOT, "%04d-%02d-%02d", SAMPLE_BIRTH_YEAR, seed.getBirthMonth(), seed.getBirthDay()),
                    String.valueOf(enrollmentYear),
                    college.getCollegeCode(),
                    major.getMajorCode(),
                    classInfo.getClassCode(),
                    valueOf(seed.getDormRoomId()),
                    "普通本科",
                    "ADMITTED",
                    seed.getPhone(),
                    seed.getEmail()
            ));
        }
        return rows;
    }

    private long queryNextIdCardNumber() {
        long maxIdCard = extractMaxLong(studentService.list().stream()
                .map(Student::getIdCard)
                .collect(Collectors.toList()), DIGITS_PATTERN);
        return maxIdCard + 1;
    }

    private List<List<String>> buildDuplicateSampleRows() {
        Student firstStudent = studentService.getOne(new LambdaQueryWrapper<Student>()
                .orderByAsc(Student::getId)
                .last("LIMIT 1"));
        if (firstStudent == null) {
            return buildSampleRows(SAMPLE_CSV_DEFINITIONS.get("sample").getSeeds());
        }
        Student secondStudent = studentService.getOne(new LambdaQueryWrapper<Student>()
                .ne(Student::getId, firstStudent.getId())
                .orderByAsc(Student::getId)
                .last("LIMIT 1"));
        Student duplicateIdCardStudent = secondStudent == null ? firstStudent : secondStudent;
        ImportMeta firstMeta = buildImportMeta(firstStudent);
        ImportMeta secondMeta = buildImportMeta(duplicateIdCardStudent);
        long nextIdCardNumber = queryNextIdCardNumber();

        return Arrays.asList(
                buildCsvRow(firstMeta, firstStudent.getAdmissionNo(), "重复录取编号演示", "男",
                        String.format(Locale.ROOT, "%018d", nextIdCardNumber++), String.format(Locale.ROOT, "%04d-09-11", SAMPLE_BIRTH_YEAR),
                        "13800001991", "dup-admission@example.edu.cn"),
                buildCsvRow(secondMeta, formatAdmissionNo(secondMeta.getEnrollmentYear(), 11), "重复身份证演示", "女",
                        duplicateIdCardStudent.getIdCard(), String.format(Locale.ROOT, "%04d-08-18", SAMPLE_BIRTH_YEAR),
                        "13800001993", "dup-idcard@example.edu.cn")
        );
    }

    private int extractMaxNumber(List<String> values, Pattern pattern) {
        int max = 0;
        for (String value : values) {
            Matcher matcher = pattern.matcher(value == null ? "" : value.trim());
            if (matcher.matches()) {
                max = Math.max(max, Integer.parseInt(matcher.group(matcher.groupCount())));
            }
        }
        return max;
    }

    private long extractMaxLong(List<String> values, Pattern pattern) {
        long max = 110101200601010000L;
        for (String value : values) {
            Matcher matcher = pattern.matcher(value == null ? "" : value.trim());
            if (matcher.matches()) {
                max = Math.max(max, Long.parseLong(matcher.group(matcher.groupCount())));
            }
        }
        return max;
    }

    private String resolveStudentUsername(AdminStudentCreateDTO dto) {
        return StringUtils.hasText(dto.getUsername()) ? dto.getUsername().trim() : dto.getAdmissionNo();
    }

    /**
     * 确保角色是可管理的（仅允许 ADMIN 和 COUNSELOR）
     */
    private void ensureManageableRole(String role) {
        if (!"ADMIN".equals(role) && !"COUNSELOR".equals(role)) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "用户管理页仅允许新增或编辑管理员、辅导员账号");
        }
    }

    /**
     * 生成辅导员编号
     */
    private String generateCounselorNo() {
        return "T" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + UUID.randomUUID().toString().substring(0, 3).toUpperCase(Locale.ROOT);
    }

    /**
     * 复制学生基础字段
     */
    private void copyStudentFields(Student student, Object source) {
        if (source instanceof AdminStudentCreateDTO) {
            AdminStudentCreateDTO dto = (AdminStudentCreateDTO) source;
            student.setAdmissionNo(dto.getAdmissionNo());
            student.setStudentNo(dto.getStudentNo());
            student.setName(dto.getName());
            student.setGender(dto.getGender());
            student.setIdCard(dto.getIdCard());
            student.setBirthDate(dto.getBirthDate());
            student.setEnrollmentYear(dto.getEnrollmentYear());
            student.setCollegeId(dto.getCollegeId());
            student.setMajorId(dto.getMajorId());
            student.setClassId(dto.getClassId());
            student.setDormRoomId(dto.getDormRoomId());
            student.setAdmissionType(dto.getAdmissionType());
            student.setStudentStatus(StringUtils.hasText(dto.getStudentStatus()) ? dto.getStudentStatus() : "ADMITTED");
            student.setRemark(dto.getRemark());
        }
    }

    /**
     * 复制学生详情字段
     * <p>支持从 AdminStudentCreateDTO（创建）和 AdminStudentProfileUpdateDTO（编辑）两种来源复制</p>
     */
    private void copyDetailFields(StudentDetail detail, Object source) {
        if (source instanceof AdminStudentCreateDTO) {
            AdminStudentCreateDTO dto = (AdminStudentCreateDTO) source;
            detail.setPhone(dto.getPhone());
            detail.setEmail(dto.getEmail());
            detail.setNation(dto.getNation());
            detail.setPoliticalStatus(dto.getPoliticalStatus());
            detail.setNativePlace(dto.getNativePlace());
            detail.setHouseholdAddress(dto.getHouseholdAddress());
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
        } else if (source instanceof AdminStudentProfileUpdateDTO) {
            AdminStudentProfileUpdateDTO dto = (AdminStudentProfileUpdateDTO) source;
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
        }
    }

    /**
     * 计算填写状态（创建时）
     */
    private Integer calculateFillStatus(AdminStudentCreateDTO dto) {
        return isProfileFilled(dto.getPhone(), dto.getFamilyAddress(), dto.getEmergencyContactName(), dto.getEmergencyContactPhone()) ? 1 : 0;
    }

    /**
     * 计算填写状态（编辑时）
     */
    private Integer calculateFillStatus(AdminStudentProfileUpdateDTO dto) {
        return isProfileFilled(dto.getPhone(), dto.getFamilyAddress(), dto.getEmergencyContactName(), dto.getEmergencyContactPhone()) ? 1 : 0;
    }

    /**
     * 应用导入批次排序
     */
    private void applyImportBatchSorting(LambdaQueryWrapper<ImportBatch> wrapper, ImportBatchQueryDTO queryDTO) {
        boolean ascending = isAscending(queryDTO.getSortOrder());
        String sortBy = StringUtils.hasText(queryDTO.getSortBy()) ? queryDTO.getSortBy() : "importTime";
        switch (sortBy) {
            case "totalCount":
                wrapper.orderBy(true, ascending, ImportBatch::getTotalCount)
                        .orderByDesc(ImportBatch::getImportTime);
                break;
            case "successCount":
                wrapper.orderBy(true, ascending, ImportBatch::getSuccessCount)
                        .orderByDesc(ImportBatch::getImportTime);
                break;
            case "failCount":
                wrapper.orderBy(true, ascending, ImportBatch::getFailCount)
                        .orderByDesc(ImportBatch::getImportTime);
                break;
            case "importTime":
            default:
                wrapper.orderBy(true, ascending, ImportBatch::getImportTime);
                break;
        }
    }

    private List<ImportBatch> sanitizeImportBatchTimes(List<ImportBatch> records, ImportBatchQueryDTO queryDTO) {
        if (records == null || records.isEmpty()) {
            return records;
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime futureThreshold = now.plusDays(IMPORT_TIME_FUTURE_TOLERANCE_DAYS);
        int fallbackIndex = 0;
        for (ImportBatch batch : records) {
            if (batch == null) {
                continue;
            }
            LocalDateTime importTime = batch.getImportTime();
            if (importTime != null && importTime.isAfter(futureThreshold)) {
                batch.setImportTime(resolveRecentImportTime(batch, now.minusMinutes(fallbackIndex)));
                fallbackIndex++;
            }
        }

        String sortBy = StringUtils.hasText(queryDTO.getSortBy()) ? queryDTO.getSortBy() : "importTime";
        if (!"importTime".equals(sortBy)) {
            return records;
        }
        boolean ascending = isAscending(queryDTO.getSortOrder());
        Comparator<ImportBatch> comparator = Comparator.comparing(
                ImportBatch::getImportTime,
                Comparator.nullsLast(LocalDateTime::compareTo)
        );
        records.sort(ascending ? comparator : comparator.reversed());
        return records;
    }

    private LocalDateTime resolveRecentImportTime(ImportBatch batch, LocalDateTime fallbackTime) {
        LocalDateTime updateTime = batch.getUpdateTime();
        if (updateTime != null && !updateTime.isAfter(LocalDateTime.now().plusDays(IMPORT_TIME_FUTURE_TOLERANCE_DAYS))) {
            return updateTime;
        }
        LocalDateTime createTime = batch.getCreateTime();
        if (createTime != null && !createTime.isAfter(LocalDateTime.now().plusDays(IMPORT_TIME_FUTURE_TOLERANCE_DAYS))) {
            return createTime;
        }
        return fallbackTime;
    }

    /**
     * 应用操作日志排序
     */
    private void applyOperationLogSorting(LambdaQueryWrapper<OperationLog> wrapper, OperationLogQueryDTO queryDTO) {
        boolean ascending = isAscending(queryDTO.getSortOrder());
        String sortBy = StringUtils.hasText(queryDTO.getSortBy()) ? queryDTO.getSortBy() : "operationTime";
        switch (sortBy) {
            case "result":
                wrapper.orderBy(true, ascending, OperationLog::getResult)
                        .orderByDesc(OperationLog::getOperationTime);
                break;
            case "operatorRole":
                wrapper.orderBy(true, ascending, OperationLog::getOperatorRole)
                        .orderByDesc(OperationLog::getOperationTime);
                break;
            case "operationType":
                wrapper.orderBy(true, ascending, OperationLog::getOperationType)
                        .orderByDesc(OperationLog::getOperationTime);
                break;
            case "operationTime":
            default:
                wrapper.orderBy(true, ascending, OperationLog::getOperationTime);
                break;
        }
    }

    private boolean isAscending(String sortOrder) {
        return "ascending".equalsIgnoreCase(sortOrder) || "asc".equalsIgnoreCase(sortOrder);
    }

    private LambdaQueryWrapper<OperationLog> buildOperationLogQuery(OperationLogQueryDTO queryDTO) {
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(queryDTO.getOperatorName())) {
            wrapper.like(OperationLog::getOperatorName, queryDTO.getOperatorName().trim());
        }
        if (StringUtils.hasText(queryDTO.getOperatorRole())) {
            wrapper.eq(OperationLog::getOperatorRole, queryDTO.getOperatorRole());
        }
        if (StringUtils.hasText(queryDTO.getModule())) {
            wrapper.eq(OperationLog::getModule, queryDTO.getModule());
        }
        if (StringUtils.hasText(queryDTO.getOperationType())) {
            wrapper.eq(OperationLog::getOperationType, queryDTO.getOperationType());
        }
        if (StringUtils.hasText(queryDTO.getResult())) {
            wrapper.eq(OperationLog::getResult, queryDTO.getResult());
        }
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(item -> item.like(OperationLog::getOperationDesc, queryDTO.getKeyword())
                    .or().like(OperationLog::getTargetType, queryDTO.getKeyword())
                    .or().like(OperationLog::getRequestUri, queryDTO.getKeyword())
                    .or().like(OperationLog::getErrorMessage, queryDTO.getKeyword()));
        }
        if (queryDTO.getStartTime() != null) {
            wrapper.ge(OperationLog::getOperationTime, queryDTO.getStartTime());
        }
        if (queryDTO.getEndTime() != null) {
            wrapper.le(OperationLog::getOperationTime, queryDTO.getEndTime());
        }
        applyOperationLogSorting(wrapper, queryDTO);
        return wrapper;
    }

    private List<OperationLog> listOperationLogs(OperationLogQueryDTO queryDTO) {
        return operationLogService.list(buildOperationLogQuery(queryDTO));
    }

    /**
     * 判断个人信息是否填写完整
     * <p>必须有手机号、家庭地址、紧急联系人姓名和电话</p>
     */
    private boolean isProfileFilled(String phone, String familyAddress, String emergencyContactName, String emergencyContactPhone) {
        return StringUtils.hasText(phone)
                && StringUtils.hasText(familyAddress)
                && StringUtils.hasText(emergencyContactName)
                && StringUtils.hasText(emergencyContactPhone);
    }

    /**
     * 返回默认状态（null 时返回 1：启用）
     */
    private int defaultStatus(Integer status) {
        return status == null ? 1 : status;
    }

    /**
     * 获取学生实体，不存在则抛异常
     */
    private Student getStudent(Long studentId) {
        Student entity = studentService.getById(studentId);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "学生不存在");
        }
        return entity;
    }

    /**
     * 获取学生详情实体，不存在则抛异常
     */
    private StudentDetail getStudentDetail(Long studentId) {
        StudentDetail entity = studentDetailService.getOne(new LambdaQueryWrapper<StudentDetail>()
                .eq(StudentDetail::getStudentId, studentId)
                .last("LIMIT 1"));
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "学生详情不存在");
        }
        return entity;
    }

    /**
     * 获取报到状态实体，不存在则抛异常
     */
    private CheckinStatus getCheckinStatus(Long studentId) {
        CheckinStatus entity = checkinStatusService.getOne(new LambdaQueryWrapper<CheckinStatus>()
                .eq(CheckinStatus::getStudentId, studentId)
                .last("LIMIT 1"));
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "报到状态不存在");
        }
        return entity;
    }

    /**
     * 获取用户实体，不存在则抛异常
     */
    private SysUser getUser(Long userId) {
        SysUser entity = sysUserService.getById(userId);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return entity;
    }

    /**
     * 获取学院实体，不存在则抛异常
     */
    private College getCollege(Long id) {
        College entity = collegeService.getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "学院不存在");
        }
        return entity;
    }

    /**
     * 获取专业实体，不存在则抛异常
     */
    private Major getMajor(Long id) {
        Major entity = majorService.getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "专业不存在");
        }
        return entity;
    }

    /**
     * 获取班级实体，不存在则抛异常
     */
    private ClassInfo getClassInfo(Long id) {
        ClassInfo entity = classInfoService.getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "班级不存在");
        }
        return entity;
    }

    /**
     * 获取宿舍楼实体，不存在则抛异常
     */
    private DormBuilding getDormBuilding(Long id) {
        DormBuilding entity = dormBuildingService.getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "宿舍楼不存在");
        }
        return entity;
    }

    /**
     * 获取宿舍房间实体，不存在则抛异常
     */
    private DormRoom getDormRoom(Long id) {
        DormRoom entity = dormRoomService.getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "宿舍房间不存在");
        }
        return entity;
    }

    /**
     * 获取材料类型实体，不存在则抛异常
     */
    private MaterialType getMaterialType(Long id) {
        MaterialType entity = materialTypeService.getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "材料类型不存在");
        }
        return entity;
    }

    /**
     * 获取发放事项类型实体，不存在则抛异常
     */
    private IssuedItemType getIssuedItemType(Long id) {
        IssuedItemType entity = issuedItemTypeService.getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "发放事项类型不存在");
        }
        return entity;
    }

    /**
     * 确保学院编码/名称/学号段唯一
     */
    private void ensureCollegeUnique(Long excludeId, String code, String name, String studentNoPrefix) {
        ensureEntityUnique(collegeService, College::getCollegeCode, code, excludeId, College::getId, "学院编码已存在");
        ensureEntityUnique(collegeService, College::getCollegeName, name, excludeId, College::getId, "学院名称已存在");
        ensureEntityUnique(collegeService, College::getStudentNoPrefix, studentNoPrefix.trim(), excludeId, College::getId, "学院学号段已存在");
    }

    /**
     * 确保专业编码唯一；当专业名称重复时，要求层次非空且名称+层次唯一
     */
    private void ensureMajorUnique(Long excludeId, String code, String name, String degreeType) {
        ensureEntityUnique(majorService, Major::getMajorCode, code, excludeId, Major::getId, "专业编码已存在");

        List<Major> duplicatedNameMajors = majorService.list(new LambdaQueryWrapper<Major>()
                .eq(Major::getMajorName, name)
                .ne(excludeId != null, Major::getId, excludeId));
        if (duplicatedNameMajors.isEmpty()) {
            return;
        }
        if (!StringUtils.hasText(degreeType)) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "同名专业需填写本科/硕士");
        }
        boolean duplicatedNameAndDegreeType = duplicatedNameMajors.stream()
                .anyMatch(item -> Objects.equals(trimToNull(item.getDegreeType()), degreeType));
        if (duplicatedNameAndDegreeType) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "同名专业的培养层次已存在");
        }
    }

    /**
     * 确保班级编码唯一
     */
    private void ensureClassUnique(Long excludeId, String code) {
        ensureEntityUnique(classInfoService, ClassInfo::getClassCode, code, excludeId, ClassInfo::getId, "班级编码已存在");
    }

    /**
     * 确保同一宿舍楼下房间号唯一
     */
    private void ensureDormRoomUnique(Long excludeId, Long buildingId, String roomNo) {
        LambdaQueryWrapper<DormRoom> wrapper = new LambdaQueryWrapper<DormRoom>()
                .eq(DormRoom::getBuildingId, buildingId)
                .eq(DormRoom::getRoomNo, roomNo);
        if (excludeId != null) {
            wrapper.ne(DormRoom::getId, excludeId);
        }
        if (dormRoomService.count(wrapper) > 0) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "宿舍房间已存在");
        }
    }

    /**
     * 确保材料编码唯一
     */
    private void ensureMaterialTypeUnique(Long excludeId, String code) {
        ensureEntityUnique(materialTypeService, MaterialType::getMaterialCode, code, excludeId, MaterialType::getId, "材料编码已存在");
    }

    /**
     * 确保事项编码唯一
     */
    private void ensureIssuedItemTypeUnique(Long excludeId, String code) {
        ensureEntityUnique(issuedItemTypeService, IssuedItemType::getItemCode, code, excludeId, IssuedItemType::getId, "事项编码已存在");
    }

    /**
     * 通用实体唯一性校验
     */
    private <T, E> void ensureEntityUnique(com.baomidou.mybatisplus.extension.service.IService<E> service,
                                           com.baomidou.mybatisplus.core.toolkit.support.SFunction<E, T> valueColumn,
                                           T value,
                                           Long excludeId,
                                           com.baomidou.mybatisplus.core.toolkit.support.SFunction<E, Long> idColumn,
                                           String message) {
        LambdaQueryWrapper<E> wrapper = new LambdaQueryWrapper<E>().eq(valueColumn, value);
        if (excludeId != null) {
            wrapper.ne(idColumn, excludeId);
        }
        if (service.count(wrapper) > 0) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, message);
        }
    }

    /**
     * 构建只查询启用状态的查询条件
     */
    private <E> LambdaQueryWrapper<E> activeWrapper(com.baomidou.mybatisplus.core.toolkit.support.SFunction<E, Integer> statusColumn) {
        return new LambdaQueryWrapper<E>().eq(statusColumn, 1);
    }

    /**
     * 解析 CSV 文件
     * <p>读取 UTF-8 编码的 CSV，第一行为表头，后续为数据行</p>
     * <p>支持 BOM 头移除、双引号转义</p>
     */
    private List<Map<String, String>> parseCsv(MultipartFile file) {
        try (BufferedReader reader = new BufferedReader(new java.io.InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (!StringUtils.hasText(headerLine)) {
                throw new BusinessException(ResultCode.VALIDATION_ERROR, "CSV 表头不匹配，请使用系统模板");
            }
            List<String> headers = parseCsvLine(stripBom(headerLine));
            validateImportHeaders(headers);
            List<Map<String, String>> rows = new ArrayList<>();
            String line;
            while ((line = reader.readLine()) != null) {
                if (!StringUtils.hasText(line)) {
                    continue;
                }
                List<String> values = parseCsvLine(line);
                Map<String, String> row = new LinkedHashMap<>();
                for (int index = 0; index < headers.size(); index++) {
                    row.put(headers.get(index), index < values.size() ? values.get(index).trim() : "");
                }
                rows.add(row);
            }
            if (rows.isEmpty()) {
                throw new BusinessException(ResultCode.VALIDATION_ERROR, "CSV 文件没有可导入的数据行");
            }
            return rows;
        } catch (BusinessException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new BusinessException(ResultCode.FAIL, "CSV 文件解析失败，请确认使用 UTF-8 编码和正确格式");
        }
    }

    /**
     * 解析 CSV 行（支持双引号转义）
     */
    private List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int index = 0; index < line.length(); index++) {
            char ch = line.charAt(index);
            if (ch == '"') {
                if (inQuotes && index + 1 < line.length() && line.charAt(index + 1) == '"') {
                    current.append('"');
                    index++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        if (inQuotes) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "CSV 文件解析失败，请确认使用 UTF-8 编码和正确格式");
        }
        values.add(current.toString());
        return values;
    }

    /**
     * 验证导入表头是否匹配系统模板
     */
    private void validateImportHeaders(List<String> headers) {
        List<String> normalized = headers.stream()
                .map(item -> item == null ? "" : item.trim())
                .collect(Collectors.toList());
        if (!IMPORT_HEADERS.equals(normalized) && !LEGACY_IMPORT_HEADERS.equals(normalized)) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "CSV 表头不匹配，请使用系统模板");
        }
    }

    /**
     * 去除 UTF-8 BOM 头
     */
    private String stripBom(String line) {
        return line != null && !line.isEmpty() && line.charAt(0) == '﻿' ? line.substring(1) : line;
    }

    private void normalizeMajorSaveDTO(MajorSaveDTO dto) {
        dto.setMajorCode(dto.getMajorCode().trim());
        dto.setMajorName(dto.getMajorName().trim());
        dto.setDegreeType(trimToNull(dto.getDegreeType()));
    }

    /**
     * 将 CSV 行转换为创建 DTO
     * <p>解析各字段值，将编码转换为对应的 ID（学院编码、专业编码、班级编码）</p>
     */
    private AdminStudentCreateDTO convertImportRow(Map<String, String> row) {
        AdminStudentCreateDTO dto = new AdminStudentCreateDTO();
        dto.setAdmissionNo(requiredValue(row, "admissionNo"));
        dto.setName(requiredValue(row, "name"));
        dto.setGender(trimToNull(row.get("gender")));
        dto.setIdCard(requiredValue(row, "idCard"));
        dto.setBirthDate(parseDate(row.get("birthDate"), "birthDate"));
        dto.setEnrollmentYear(parseInteger(requiredValue(row, "enrollmentYear"), "enrollmentYear"));
        validateAdmissionNo(dto.getAdmissionNo(), dto.getEnrollmentYear(), "admissionNo");
        Long collegeId = resolveCollegeId(requiredValue(row, "collegeCode"));
        Long majorId = resolveMajorId(requiredValue(row, "majorCode"), collegeId);
        Long classId = resolveClassId(requiredValue(row, "classCode"), collegeId, majorId);
        dto.setCollegeId(collegeId);
        dto.setMajorId(majorId);
        dto.setClassId(classId);
        if (StringUtils.hasText(row.get("dormRoomId"))) {
            dto.setDormRoomId(resolveDormRoomId(row.get("dormRoomId").trim()));
        }
        dto.setAdmissionType(trimToNull(row.get("admissionType")));
        dto.setStudentStatus(trimToNull(row.get("studentStatus")));
        dto.setPhone(trimToNull(row.get("phone")));
        dto.setEmail(trimToNull(row.get("email")));
        dto.setStatus(1);
        return dto;
    }

    /**
     * 获取必填字段值，为空则抛异常
     */
    private String requiredValue(Map<String, String> row, String key) {
        String value = row.get(key);
        if (!StringUtils.hasText(value)) {
            throw new ImportRowException(key, importFieldLabel(key) + "不能为空");
        }
        return value.trim();
    }

    /**
     * 解析整数
     */
    private Integer parseInteger(String value, String fieldName) {
        try {
            return Integer.valueOf(value.trim());
        } catch (Exception exception) {
            throw new ImportRowException(fieldName, importFieldLabel(fieldName) + "格式错误，应为整数");
        }
    }

    /**
     * 解析日期（yyyy-MM-dd）
     */
    private LocalDate parseDate(String value, String fieldName) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim(), DATE_FORMATTER);
        } catch (Exception exception) {
            throw new ImportRowException(fieldName, importFieldLabel(fieldName) + "格式错误，应为 yyyy-MM-dd");
        }
    }

    /**
     * 根据学院编码解析学院 ID
     */
    private Long resolveCollegeId(String collegeCode) {
        College entity = collegeService.getOne(new LambdaQueryWrapper<College>()
                .eq(College::getCollegeCode, collegeCode)
                .last("LIMIT 1"));
        if (entity == null) {
            throw new ImportRowException("collegeCode", "学院编码不存在：" + collegeCode);
        }
        normalizeStudentNoPrefix(entity.getStudentNoPrefix(), entity.getCollegeName());
        return entity.getId();
    }

    /**
     * 根据专业编码解析专业 ID，同时校验专业属于指定学院
     */
    private Long resolveMajorId(String majorCode, Long collegeId) {
        Major entity = majorService.getOne(new LambdaQueryWrapper<Major>()
                .eq(Major::getMajorCode, majorCode)
                .last("LIMIT 1"));
        if (entity == null) {
            throw new ImportRowException("majorCode", "专业编码不存在：" + majorCode);
        }
        if (!Objects.equals(entity.getCollegeId(), collegeId)) {
            throw new ImportRowException("majorCode", "专业编码与学院编码不匹配：" + majorCode);
        }
        return entity.getId();
    }

    /**
     * 根据班级编码解析班级 ID，同时校验班级属于指定学院和专业
     */
    private Long resolveClassId(String classCode, Long collegeId, Long majorId) {
        ClassInfo entity = classInfoService.getOne(new LambdaQueryWrapper<ClassInfo>()
                .eq(ClassInfo::getClassCode, classCode)
                .last("LIMIT 1"));
        if (entity == null) {
            throw new ImportRowException("classCode", "班级编码不存在：" + classCode);
        }
        if (!Objects.equals(entity.getCollegeId(), collegeId) || !Objects.equals(entity.getMajorId(), majorId)) {
            throw new ImportRowException("classCode", "班级编码与学院/专业编码不匹配：" + classCode);
        }
        return entity.getId();
    }

    /**
     * 根据宿舍房间 ID 解析宿舍房间
     */
    private Long resolveDormRoomId(String dormRoomId) {
        try {
            Long id = Long.valueOf(dormRoomId);
            getDormRoom(id);
            return id;
        } catch (NumberFormatException exception) {
            throw new ImportRowException("dormRoomId", "宿舍房间格式错误，应为数字");
        } catch (BusinessException exception) {
            throw new ImportRowException("dormRoomId", "宿舍房间不存在：" + dormRoomId);
        }
    }

    /**
     * 去除字符串两端空白，为空则返回 null
     */
    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    /**
     * 生成学号
     * <p>格式：入学年份(4位) + 学院学号段(4位) + 序号(4位)</p>
     * <p>序号根据该学院该入学年份最大学号 + 1 计算</p>
     */
    private String generateStudentNo(Integer enrollmentYear, Long collegeId) {
        College college = getCollege(collegeId);
        String prefix = normalizeStudentNoPrefix(college.getStudentNoPrefix(), college.getCollegeName());
        Student latestStudent = studentService.getOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getEnrollmentYear, enrollmentYear)
                .eq(Student::getCollegeId, collegeId)
                .orderByDesc(Student::getId)
                .last("LIMIT 1"));
        int nextSerial = 1;
        if (latestStudent != null) {
            nextSerial = resolveSerialFromStudentNo(latestStudent.getStudentNo(), enrollmentYear, prefix, college.getCollegeName()) + 1;
        }
        return formatStudentNo(enrollmentYear, prefix, nextSerial);
    }

    /**
     * 校验录取编号格式
     * <p>格式要求：ADM + 4位入学年份 + 4位序号，且年份必须与 enrollmentYear 一致</p>
     */
    private void validateAdmissionNo(String admissionNo, Integer enrollmentYear, String fieldName) {
        Matcher matcher = ADMISSION_NO_PATTERN.matcher(admissionNo == null ? "" : admissionNo.trim());
        if (!matcher.matches()) {
            throw new ImportRowException(fieldName, "录取编号格式错误，应为 ADM + 入学年份 + 4 位序号");
        }
        if (!Objects.equals(String.valueOf(enrollmentYear), matcher.group(1))) {
            throw new ImportRowException(fieldName, "录取编号年份必须与入学年份一致");
        }
    }

    /**
     * 从现有学号中解析序号
     */
    private int resolveSerialFromStudentNo(String studentNo, Integer enrollmentYear, String prefix, String collegeName) {
        Matcher matcher = STUDENT_NO_PATTERN.matcher(studentNo == null ? "" : studentNo.trim());
        if (!matcher.matches()
                || !Objects.equals(String.valueOf(enrollmentYear), matcher.group(1))
                || !Objects.equals(prefix, matcher.group(2))) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR,
                    "学院「" + collegeName + "」下存在不符合规范的历史学号，请先执行全量编号重建");
        }
        return Integer.parseInt(matcher.group(3));
    }

    /**
     * 格式化录取编号
     * <p>格式：ADM + 4位入学年份 + 4位序号（如 ADM20260001）</p>
     */
    private String formatAdmissionNo(Integer enrollmentYear, int serial) {
        return String.format(Locale.ROOT, "ADM%04d%04d", enrollmentYear, serial);
    }

    /**
     * 格式化学号
     * <p>格式：4位入学年份 + 4位学号段 + 4位序号（如 2026CS010001）</p>
     */
    private String formatStudentNo(Integer enrollmentYear, String prefix, int serial) {
        return String.format(Locale.ROOT, "%04d%s%04d", enrollmentYear, prefix, serial);
    }

    /**
     * 查询指定年份的下一个录取编号序号
     * <p>同时检查 student 表和 sys_user 表中的已有录取编号</p>
     */
    private Map<Integer, Integer> queryNextAdmissionSerialsByYear(java.util.Set<Integer> years) {
        Map<Integer, Integer> maxSerialByYear = new HashMap<>();
        for (Student student : studentService.list()) {
            collectAdmissionSerial(maxSerialByYear, student.getAdmissionNo());
        }
        for (SysUser user : sysUserService.list()) {
            collectAdmissionSerial(maxSerialByYear, user.getUsername());
        }
        Map<Integer, Integer> nextSerialByYear = new HashMap<>();
        for (Integer year : years) {
            nextSerialByYear.put(year, maxSerialByYear.getOrDefault(year, 0) + 1);
        }
        return nextSerialByYear;
    }

    /**
     * 收集录取编号中的年份和序号
     */
    private void collectAdmissionSerial(Map<Integer, Integer> maxSerialByYear, String admissionNo) {
        Matcher matcher = ADMISSION_NO_PATTERN.matcher(admissionNo == null ? "" : admissionNo.trim());
        if (!matcher.matches()) {
            return;
        }
        Integer year = Integer.valueOf(matcher.group(1));
        Integer serial = Integer.valueOf(matcher.group(2));
        maxSerialByYear.merge(year, serial, Math::max);
    }

    /**
     * 构建导入元数据（用于示例生成）
     */
    private ImportMeta buildImportMeta(Student student) {
        College college = getCollege(student.getCollegeId());
        Major major = getMajor(student.getMajorId());
        ClassInfo classInfo = getClassInfo(student.getClassId());
        return new ImportMeta(
                student.getEnrollmentYear(),
                college.getCollegeCode(),
                major.getMajorCode(),
                classInfo.getClassCode(),
                student.getDormRoomId() == null ? "" : String.valueOf(student.getDormRoomId())
        );
    }

    /**
     * 构建 CSV 行（用于示例生成）
     */
    private List<String> buildCsvRow(ImportMeta meta,
                                     String admissionNo,
                                     String name,
                                     String gender,
                                     String idCard,
                                     String birthDate,
                                     String phone,
                                     String email) {
        return Arrays.asList(
                admissionNo,
                name,
                gender,
                idCard,
                birthDate,
                String.valueOf(meta.getEnrollmentYear()),
                meta.getCollegeCode(),
                meta.getMajorCode(),
                meta.getClassCode(),
                meta.getDormRoomId(),
                "普通本科",
                "ADMITTED",
                phone,
                email
        );
    }

    /**
     * 验证编号重建计划的唯一性
     * <p>确保所有新生成的录取编号和学号不冲突，且不与现有系统用户的登录账号冲突</p>
     */
    private void validateIdentifierRebuildPlans(List<IdentifierRebuildPlan> plans) {
        java.util.Set<String> admissions = new java.util.HashSet<>();
        java.util.Set<String> studentNos = new java.util.HashSet<>();
        for (IdentifierRebuildPlan plan : plans) {
            if (!admissions.add(plan.getExpectedAdmissionNo())) {
                throw new BusinessException(ResultCode.VALIDATION_ERROR, "录取编号生成冲突：" + plan.getExpectedAdmissionNo());
            }
            if (!studentNos.add(plan.getExpectedStudentNo())) {
                throw new BusinessException(ResultCode.VALIDATION_ERROR, "学号生成冲突：" + plan.getExpectedStudentNo());
            }
        }
        Map<Long, IdentifierRebuildPlan> syncPlansByUserId = plans.stream()
                .filter(IdentifierRebuildPlan::isSyncUsername)
                .filter(plan -> plan.getUser() != null)
                .collect(Collectors.toMap(plan -> plan.getUser().getId(), plan -> plan));
        for (SysUser user : sysUserService.list()) {
            IdentifierRebuildPlan syncPlan = syncPlansByUserId.get(user.getId());
            if (syncPlan != null) {
                continue;
            }
            String username = trimToNull(user.getUsername());
            if (!StringUtils.hasText(username)) {
                continue;
            }
            if (admissions.contains(username)) {
                throw new BusinessException(ResultCode.VALIDATION_ERROR, "重建后录取编号与现有登录账号冲突：" + username);
            }
            if (studentNos.contains(username)) {
                throw new BusinessException(ResultCode.VALIDATION_ERROR, "重建后学号与现有登录账号冲突：" + username);
            }
        }
    }

    /**
     * 标准化学院学号段
     * <p>要求为 4 位数字字符串</p>
     */
    private String normalizeStudentNoPrefix(String prefix, String collegeName) {
        if (!StringUtils.hasText(prefix) || !prefix.trim().matches("\\d{4}")) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR,
                    "学院「" + collegeName + "」未配置有效的 4 位学号段");
        }
        return prefix.trim();
    }

    /**
     * 构建材料导出数据行
     */
    private List<List<String>> buildMaterialExportRows(AdminStudentQueryDTO queryDTO) {
        List<AdminStudentListVO> students = studentMapper.selectAdminStudentExportList(queryDTO);
        List<List<String>> rows = new ArrayList<>();
        for (AdminStudentListVO student : students) {
            List<StudentMaterialVO> materials = new ArrayList<>(studentDataAssembler.buildMaterials(student.getStudentId()));
            sortMaterialDetails(materials, queryDTO.getDetailSortBy(), queryDTO.getDetailSortOrder());
            for (StudentMaterialVO material : materials) {
                rows.add(Arrays.asList(
                        valueOf(student.getAdmissionNo()), valueOf(student.getStudentNo()), valueOf(student.getName()),
                        valueOf(material.getMaterialCode()), valueOf(material.getMaterialName()), valueOf(material.getSubmitMode()),
                        valueOf(material.getRequiredFlag()), valueOf(material.getMaterialStatus()), valueOf(material.getSubmitTime()),
                        valueOf(material.getReviewTime()), valueOf(material.getReviewComment()), valueOf(material.getLatestFileId()),
                        valueOf(material.getFileName())
                ));
            }
        }
        return rows;
    }

    /**
     * 构建物品发放导出数据行
     */
    private List<List<String>> buildIssuedItemExportRows(AdminStudentQueryDTO queryDTO) {
        List<AdminStudentListVO> students = studentMapper.selectAdminStudentExportList(queryDTO);
        List<List<String>> rows = new ArrayList<>();
        for (AdminStudentListVO student : students) {
            List<StudentIssuedItemVO> issuedItems = new ArrayList<>(studentDataAssembler.buildIssuedItems(student.getStudentId()));
            sortIssuedItems(issuedItems, queryDTO.getDetailSortBy(), queryDTO.getDetailSortOrder());
            for (StudentIssuedItemVO item : issuedItems) {
                rows.add(Arrays.asList(
                        valueOf(student.getAdmissionNo()), valueOf(student.getStudentNo()), valueOf(student.getName()),
                        valueOf(item.getItemCode()), valueOf(item.getItemName()), valueOf(item.getNeedIdentifier()),
                        valueOf(item.getItemIdentifier()), valueOf(item.getIssueStatus()), valueOf(item.getIssueTime()),
                        valueOf(item.getReceiveConfirmTime()), valueOf(item.getRecommendedIdentifier())
                ));
            }
        }
        return rows;
    }

    /**
     * 材料详情排序
     */
    private void sortMaterialDetails(List<StudentMaterialVO> materials, String sortBy, String sortOrder) {
        if (materials == null || materials.isEmpty() || !StringUtils.hasText(sortBy)) {
            return;
        }
        Comparator<StudentMaterialVO> comparator;
        switch (sortBy) {
            case "materialStatus":
                comparator = Comparator.comparing(StudentMaterialVO::getMaterialStatus, Comparator.nullsLast(String::compareTo));
                break;
            case "submitTime":
                comparator = Comparator.comparing(StudentMaterialVO::getSubmitTime, Comparator.nullsLast(LocalDateTime::compareTo));
                break;
            case "reviewTime":
                comparator = Comparator.comparing(StudentMaterialVO::getReviewTime, Comparator.nullsLast(LocalDateTime::compareTo));
                break;
            default:
                return;
        }
        if (!isAscending(sortOrder)) {
            comparator = comparator.reversed();
        }
        materials.sort(comparator.thenComparing(StudentMaterialVO::getStudentMaterialId, Comparator.nullsLast(Long::compareTo)));
    }

    /**
     * 物品发放详情排序
     */
    private void sortIssuedItems(List<StudentIssuedItemVO> items, String sortBy, String sortOrder) {
        if (items == null || items.isEmpty() || !StringUtils.hasText(sortBy)) {
            return;
        }
        Comparator<StudentIssuedItemVO> comparator;
        switch (sortBy) {
            case "issueStatus":
                comparator = Comparator.comparing(StudentIssuedItemVO::getIssueStatus, Comparator.nullsLast(String::compareTo));
                break;
            case "issueTime":
                comparator = Comparator.comparing(StudentIssuedItemVO::getIssueTime, Comparator.nullsLast(LocalDateTime::compareTo));
                break;
            default:
                return;
        }
        if (!isAscending(sortOrder)) {
            comparator = comparator.reversed();
        }
        items.sort(comparator.thenComparing(StudentIssuedItemVO::getIssueRecordId, Comparator.nullsLast(Long::compareTo)));
    }

    /**
     * 写入 CSV 到 HttpServletResponse
     * <p>使用 UTF-8 编码 + BOM 头（兼容 Excel），流式写入</p>
     */
    private void writeCsv(HttpServletResponse response, String fileName, List<String> headers, List<List<String>> rows) {
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("text/csv;charset=UTF-8");
        try {
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" +
                    URLEncoder.encode(fileName, StandardCharsets.UTF_8.name()));
            Writer writer = new OutputStreamWriter(response.getOutputStream(), StandardCharsets.UTF_8);
            writer.write('﻿');
            writer.write(toCsvRow(headers));
            writer.write("\n");
            for (List<String> row : rows) {
                writer.write(toCsvRow(row));
                writer.write("\n");
            }
            writer.flush();
        } catch (IOException exception) {
            throw new BusinessException(ResultCode.FAIL, "导出 CSV 失败: " + exception.getMessage());
        }
    }

    /**
     * 将行数据转换为 CSV 格式字符串
     */
    private String toCsvRow(List<String> values) {
        return values.stream().map(this::escapeCsv).collect(Collectors.joining(","));
    }

    /**
     * CSV 字段转义（处理逗号、引号、换行符）
     */
    private String escapeCsv(String value) {
        String safe = value == null ? "" : value;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }

    /**
     * null 安全的值转换
     */
    private String valueOf(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static Map<String, String> buildImportFieldLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("admissionNo", "录取编号");
        labels.put("studentNo", "学号（旧模板列，系统忽略）");
        labels.put("name", "姓名");
        labels.put("gender", "性别");
        labels.put("idCard", "身份证号");
        labels.put("birthDate", "出生日期");
        labels.put("enrollmentYear", "入学年份");
        labels.put("collegeCode", "学院编码");
        labels.put("majorCode", "专业编码");
        labels.put("classCode", "班级编码");
        labels.put("dormRoomId", "宿舍房间");
        labels.put("admissionType", "录取类型");
        labels.put("studentStatus", "学籍状态");
        labels.put("phone", "手机号");
        labels.put("email", "邮箱");
        labels.put("username", "登录账号");
        labels.put("row", "整行数据");
        return labels;
    }

    private static Map<String, SampleCsvDefinition> buildSampleDefinitions() {
        Map<String, SampleCsvDefinition> definitions = new LinkedHashMap<>();
        List<SampleSeed> commonSeeds = Arrays.asList(
                new SampleSeed("林悦", "女", "CS", "CS01", "CS2601", "3", "13800001232", "linyue@example.edu.cn", 9, 9),
                new SampleSeed("吴彬", "男", "CS", "SE", "SE2601", "1", "13800001231", "wubin@example.edu.cn", 8, 8),
                new SampleSeed("顾然", "男", "MGMT", "ACC", "ACC2601", "2", "13800001233", "guran@example.edu.cn", 10, 10)
        );
        definitions.put("sample", new SampleCsvDefinition("freshman_import_sample.csv", commonSeeds));
        definitions.put("mixed", new SampleCsvDefinition("freshman_import_混合专业班级_示例.csv", commonSeeds));
        definitions.put("se2601", new SampleCsvDefinition("freshman_import_软件工程2601班_示例.csv", Collections.singletonList(
                new SampleSeed("程远航", "男", "CS", "SE", "SE2601", "1", "13800001281", "chengyuanhang@example.edu.cn", 7, 7)
        )));
        definitions.put("cs2601", new SampleCsvDefinition("freshman_import_计算机科学与技术2601班_示例.csv", Collections.singletonList(
                new SampleSeed("许安然", "女", "CS", "CS01", "CS2601", "3", "13800001282", "xuanran@example.edu.cn", 8, 8)
        )));
        definitions.put("acc2601", new SampleCsvDefinition("freshman_import_会计学2601班_示例.csv", Collections.singletonList(
                new SampleSeed("沈嘉木", "男", "MGMT", "ACC", "ACC2601", "2", "13800001283", "shenjiamu@example.edu.cn", 9, 9)
        )));
        definitions.put("duplicate", new SampleCsvDefinition("freshman_import_重复数据演示.csv", Collections.emptyList()));
        return definitions;
    }

    private static class SampleCsvDefinition {
        private final String fileName;
        private final List<SampleSeed> seeds;

        private SampleCsvDefinition(String fileName, List<SampleSeed> seeds) {
            this.fileName = fileName;
            this.seeds = seeds;
        }

        private String getFileName() {
            return fileName;
        }

        private List<SampleSeed> getSeeds() {
            return seeds;
        }
    }

    private static class SampleSeed {
        private final String name;
        private final String gender;
        private final String collegeCode;
        private final String majorCode;
        private final String classCode;
        private final String dormRoomId;
        private final String phone;
        private final String email;
        private final int birthMonth;
        private final int birthDay;

        private SampleSeed(String name, String gender, String collegeCode, String majorCode, String classCode,
                           String dormRoomId, String phone, String email, int birthMonth, int birthDay) {
            this.name = name;
            this.gender = gender;
            this.collegeCode = collegeCode;
            this.majorCode = majorCode;
            this.classCode = classCode;
            this.dormRoomId = dormRoomId;
            this.phone = phone;
            this.email = email;
            this.birthMonth = birthMonth;
            this.birthDay = birthDay;
        }

        private String getName() {
            return name;
        }

        private String getGender() {
            return gender;
        }

        private String getCollegeCode() {
            return collegeCode;
        }

        private String getMajorCode() {
            return majorCode;
        }

        private String getClassCode() {
            return classCode;
        }

        private String getDormRoomId() {
            return dormRoomId;
        }

        private String getPhone() {
            return phone;
        }

        private String getEmail() {
            return email;
        }

        private int getBirthMonth() {
            return birthMonth;
        }

        private int getBirthDay() {
            return birthDay;
        }
    }

    private static class ImportMeta {
        private final int enrollmentYear;
        private final String collegeCode;
        private final String majorCode;
        private final String classCode;
        private final String dormRoomId;

        private ImportMeta(int enrollmentYear, String collegeCode, String majorCode, String classCode, String dormRoomId) {
            this.enrollmentYear = enrollmentYear;
            this.collegeCode = collegeCode;
            this.majorCode = majorCode;
            this.classCode = classCode;
            this.dormRoomId = dormRoomId;
        }

        private int getEnrollmentYear() {
            return enrollmentYear;
        }

        private String getCollegeCode() {
            return collegeCode;
        }

        private String getMajorCode() {
            return majorCode;
        }

        private String getClassCode() {
            return classCode;
        }

        private String getDormRoomId() {
            return dormRoomId;
        }
    }

    private static class IdentifierRebuildPlan {
        private final Student student;
        private final SysUser user;
        private final String expectedAdmissionNo;
        private final String expectedStudentNo;
        private final boolean syncUsername;

        private IdentifierRebuildPlan(Student student, SysUser user, String expectedAdmissionNo, String expectedStudentNo, boolean syncUsername) {
            this.student = student;
            this.user = user;
            this.expectedAdmissionNo = expectedAdmissionNo;
            this.expectedStudentNo = expectedStudentNo;
            this.syncUsername = syncUsername;
        }

        private Student getStudent() {
            return student;
        }

        private SysUser getUser() {
            return user;
        }

        private String getExpectedAdmissionNo() {
            return expectedAdmissionNo;
        }

        private String getExpectedStudentNo() {
            return expectedStudentNo;
        }

        private boolean isSyncUsername() {
            return syncUsername;
        }
    }
}
