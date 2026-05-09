package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.freshman.checkin.common.ResultCode;
import com.freshman.checkin.dto.AdminStudentProfileUpdateDTO;
import com.freshman.checkin.dto.MajorSaveDTO;
import com.freshman.checkin.entity.CheckinStatus;
import com.freshman.checkin.entity.College;
import com.freshman.checkin.entity.Major;
import com.freshman.checkin.entity.Student;
import com.freshman.checkin.entity.StudentDetail;
import com.freshman.checkin.exception.BusinessException;
import com.freshman.checkin.mapper.StudentMapper;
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
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Collections;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminManagementServiceImplTest {

    private final StudentService studentService = mock(StudentService.class);
    private final StudentDetailService studentDetailService = mock(StudentDetailService.class);
    private final CheckinStatusService checkinStatusService = mock(CheckinStatusService.class);
    private final StudentMaterialService studentMaterialService = mock(StudentMaterialService.class);
    private final ItemIssueRecordService itemIssueRecordService = mock(ItemIssueRecordService.class);
    private final MaterialTypeService materialTypeService = mock(MaterialTypeService.class);
    private final IssuedItemTypeService issuedItemTypeService = mock(IssuedItemTypeService.class);
    private final SysUserService sysUserService = mock(SysUserService.class);
    private final CollegeService collegeService = mock(CollegeService.class);
    private final CounselorService counselorService = mock(CounselorService.class);
    private final MajorService majorService = mock(MajorService.class);
    private final ClassInfoService classInfoService = mock(ClassInfoService.class);
    private final DormRoomService dormRoomService = mock(DormRoomService.class);
    private final DormBuildingService dormBuildingService = mock(DormBuildingService.class);
    private final ImportBatchService importBatchService = mock(ImportBatchService.class);
    private final ImportErrorRecordService importErrorRecordService = mock(ImportErrorRecordService.class);
    private final OperationLogService operationLogService = mock(OperationLogService.class);
    private final StudentMapper studentMapper = mock(StudentMapper.class);
    private final OperationLogHelper operationLogHelper = mock(OperationLogHelper.class);
    private final TransactionTemplate transactionTemplate = mock(TransactionTemplate.class);
    private final StudentDataAssembler studentDataAssembler = mock(StudentDataAssembler.class);

    private AdminManagementServiceImpl createService() {
        return new AdminManagementServiceImpl(
                studentService,
                studentDetailService,
                checkinStatusService,
                studentMaterialService,
                itemIssueRecordService,
                materialTypeService,
                issuedItemTypeService,
                sysUserService,
                collegeService,
                counselorService,
                majorService,
                classInfoService,
                dormRoomService,
                dormBuildingService,
                importBatchService,
                importErrorRecordService,
                operationLogService,
                studentMapper,
                operationLogHelper,
                transactionTemplate,
                studentDataAssembler
        );
    }

    private void mockCollegeExists() {
        College college = new College();
        college.setId(1L);
        college.setCollegeName("计算机学院");
        when(collegeService.getById(1L)).thenReturn(college);
    }

    private MajorSaveDTO buildMajorDTO(String majorCode, String majorName, String degreeType) {
        MajorSaveDTO dto = new MajorSaveDTO();
        dto.setCollegeId(1L);
        dto.setMajorCode(majorCode);
        dto.setMajorName(majorName);
        dto.setDegreeType(degreeType);
        dto.setSchoolYears(4);
        dto.setStatus(1);
        return dto;
    }

    @Test
    void shouldSkipCheckinStatusUpdateWhenAdminUpdateKeepsSameProgress() {
        AdminManagementServiceImpl service = createService();

        Student student = new Student();
        student.setId(3L);
        student.setStudentStatus("ADMITTED");
        when(studentService.getById(3L)).thenReturn(student);

        StudentDetail detail = new StudentDetail();
        detail.setStudentId(3L);
        when(studentDetailService.getOne(any())).thenReturn(detail);

        CheckinStatus status = new CheckinStatus();
        status.setStudentId(3L);
        status.setInfoCompleted(1);
        status.setInfoCompletedTime(LocalDateTime.of(2026, 5, 1, 10, 0));
        status.setCurrentStep("INFO_COMPLETED");
        when(checkinStatusService.getOne(any())).thenReturn(status);

        AdminStudentProfileUpdateDTO dto = new AdminStudentProfileUpdateDTO();
        dto.setStudentStatus("ADMITTED");
        dto.setPhone("13800010003");
        dto.setFamilyAddress("河北省秦皇岛市海港区3号");
        dto.setEmergencyContactName("王母");
        dto.setEmergencyContactPhone("13910000003");

        service.updateStudent(3L, dto, 1L, "admin", "ADMIN");

        verify(checkinStatusService, never()).updateById(any(CheckinStatus.class));
    }

    @Test
    void shouldRejectCreateMajorWhenCodeExists() {
        AdminManagementServiceImpl service = createService();
        mockCollegeExists();
        when(majorService.count(any())).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createMajor(buildMajorDTO("AI01", "人工智能", null)));

        assertEquals(ResultCode.VALIDATION_ERROR, exception.getResultCode());
        assertEquals("专业编码已存在", exception.getMessage());
    }

    @Test
    void shouldAllowCreateMajorWithoutDegreeTypeWhenNameIsUnique() {
        AdminManagementServiceImpl service = createService();
        mockCollegeExists();
        when(majorService.count(any())).thenReturn(0L);
        when(majorService.list(any(Wrapper.class))).thenReturn(Collections.emptyList());

        service.createMajor(buildMajorDTO("AI03", "智能科学与技术", "   "));

        ArgumentCaptor<Major> captor = ArgumentCaptor.forClass(Major.class);
        verify(majorService).save(captor.capture());
        Major saved = captor.getValue();
        assertEquals("AI03", saved.getMajorCode());
        assertEquals("智能科学与技术", saved.getMajorName());
        assertEquals(null, saved.getDegreeType());
    }

    @Test
    void shouldRejectCreateMajorWhenNameDuplicatesWithoutDegreeType() {
        AdminManagementServiceImpl service = createService();
        mockCollegeExists();
        when(majorService.count(any())).thenReturn(0L);
        when(majorService.list(any(Wrapper.class))).thenReturn(Collections.singletonList(existingMajor(8L, "AI01", "人工智能", "本科")));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createMajor(buildMajorDTO("AI02", "人工智能", "   ")));

        assertEquals(ResultCode.VALIDATION_ERROR, exception.getResultCode());
        assertEquals("同名专业需填写本科/硕士", exception.getMessage());
    }

    @Test
    void shouldAllowCreateMajorWhenNameDuplicatesButDegreeTypeDiffers() {
        AdminManagementServiceImpl service = createService();
        mockCollegeExists();
        when(majorService.count(any())).thenReturn(0L);
        when(majorService.list(any(Wrapper.class))).thenReturn(Collections.singletonList(existingMajor(8L, "AI01", "人工智能", "本科")));

        service.createMajor(buildMajorDTO("AI02", "人工智能", "硕士"));

        ArgumentCaptor<Major> captor = ArgumentCaptor.forClass(Major.class);
        verify(majorService).save(captor.capture());
        assertEquals("硕士", captor.getValue().getDegreeType());
    }

    @Test
    void shouldRejectCreateMajorWhenNameAndDegreeTypeDuplicate() {
        AdminManagementServiceImpl service = createService();
        mockCollegeExists();
        when(majorService.count(any())).thenReturn(0L);
        when(majorService.list(any(Wrapper.class))).thenReturn(Collections.singletonList(existingMajor(8L, "AI01", "人工智能", "本科")));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createMajor(buildMajorDTO("AI02", "人工智能", "本科")));

        assertEquals(ResultCode.VALIDATION_ERROR, exception.getResultCode());
        assertEquals("同名专业的培养层次已存在", exception.getMessage());
    }

    @Test
    void shouldAllowUpdateMajorWhenKeepingSameNameAndDegreeType() {
        AdminManagementServiceImpl service = createService();
        mockCollegeExists();
        Major current = existingMajor(6L, "AI02", "人工智能", "硕士");
        when(majorService.getById(6L)).thenReturn(current);
        when(majorService.count(any())).thenReturn(0L);
        when(majorService.list(any(Wrapper.class))).thenReturn(Collections.emptyList());

        service.updateMajor(6L, buildMajorDTO(" AI02 ", " 人工智能 ", " 硕士 "));

        verify(majorService).updateById(current);
        assertEquals("AI02", current.getMajorCode());
        assertEquals("人工智能", current.getMajorName());
        assertEquals("硕士", current.getDegreeType());
    }

    private Major existingMajor(Long id, String code, String name, String degreeType) {
        Major major = new Major();
        major.setId(id);
        major.setMajorCode(code);
        major.setMajorName(name);
        major.setDegreeType(degreeType);
        return major;
    }
}
