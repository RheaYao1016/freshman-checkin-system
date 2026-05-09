package com.freshman.checkin.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.freshman.checkin.common.PageResult;
import com.freshman.checkin.common.ResultCode;
import com.freshman.checkin.dto.ImportBatchQueryDTO;
import com.freshman.checkin.dto.UserQueryDTO;
import com.freshman.checkin.dto.AdminUserUpdateDTO;
import com.freshman.checkin.entity.CheckinStatus;
import com.freshman.checkin.entity.Counselor;
import com.freshman.checkin.entity.ImportBatch;
import com.freshman.checkin.entity.Student;
import com.freshman.checkin.entity.SysUser;
import com.freshman.checkin.exception.BusinessException;
import com.freshman.checkin.exception.ImportRowException;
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
import com.freshman.checkin.vo.UserManageVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminManagementServiceImplUserManagementTest {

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
    private final StudentDataAssembler studentDataAssembler = mock(StudentDataAssembler.class);

    private AdminManagementServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AdminManagementServiceImpl(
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
                mock(TransactionTemplate.class),
                studentDataAssembler
        );
    }

    @Test
    void shouldReturnStudentLifecycleFieldsInUserList() {
        SysUser adminUser = buildUser(1L, "admin", "管理员", "ADMIN");
        SysUser studentUser = buildUser(2L, "ADM20269999", "林晓雨", "STUDENT");

        Page<SysUser> userPage = new Page<>(1, 10);
        userPage.setRecords(Arrays.asList(adminUser, studentUser));
        userPage.setTotal(2);
        when(sysUserService.page(any(Page.class), any())).thenReturn(userPage);

        Student student = new Student();
        student.setId(20L);
        student.setUserId(2L);
        student.setAdmissionNo("ADM20269999");
        student.setStudentNo("202611049999");
        when(studentService.list(any(Wrapper.class))).thenReturn(Collections.singletonList(student));

        CheckinStatus checkinStatus = new CheckinStatus();
        checkinStatus.setStudentId(20L);
        checkinStatus.setCurrentStep("NOT_STARTED");
        when(checkinStatusService.list(any(Wrapper.class))).thenReturn(Collections.singletonList(checkinStatus));

        PageResult<UserManageVO> result = service.getUsers(new UserQueryDTO());

        assertThat(result.getRecords()).hasSize(2);
        UserManageVO studentVo = result.getRecords().get(1);
        assertThat(studentVo.getAdmissionNo()).isEqualTo("ADM20269999");
        assertThat(studentVo.getStudentNo()).isEqualTo("202611049999");
        assertThat(studentVo.getActivationState()).isEqualTo("NOT_ACTIVATED");
        assertThat(studentVo.getCurrentStep()).isEqualTo("NOT_STARTED");
        assertThat(studentVo.getCanDisable()).isFalse();
        assertThat(studentVo.getDisableReason()).isEqualTo("未激活，无需禁用");

        UserManageVO adminVo = result.getRecords().get(0);
        assertThat(adminVo.getAdmissionNo()).isNull();
        assertThat(adminVo.getActivationState()).isNull();
    }

    @Test
    void shouldRejectDisablingNotActivatedStudentUser() {
        SysUser studentUser = buildUser(2L, "ADM20269999", "林晓雨", "STUDENT");
        Student student = new Student();
        student.setId(20L);
        student.setUserId(2L);
        student.setAdmissionNo("ADM20269999");

        when(sysUserService.getById(2L)).thenReturn(studentUser);
        when(studentService.getOne(any())).thenReturn(student);

        assertThatThrownBy(() -> service.disableUser(2L))
                .isInstanceOf(BusinessException.class)
                .satisfies(error -> {
                    BusinessException ex = (BusinessException) error;
                    assertThat(ex.getResultCode()).isEqualTo(ResultCode.VALIDATION_ERROR);
                    assertThat(ex.getMessage()).isEqualTo("未激活，无需禁用");
                });

        verify(sysUserService, never()).updateById(any());
    }

    @Test
    void shouldAllowDisablingActivatedStudentUser() {
        SysUser studentUser = buildUser(2L, "student_demo", "林晓雨", "STUDENT");
        Student student = new Student();
        student.setId(20L);
        student.setUserId(2L);
        student.setAdmissionNo("ADM20269999");
        student.setStatus(1);

        when(sysUserService.getById(2L)).thenReturn(studentUser);
        when(studentService.getOne(any())).thenReturn(student);

        service.disableUser(2L);

        assertThat(studentUser.getStatus()).isEqualTo(0);
        assertThat(student.getStatus()).isEqualTo(0);
        verify(sysUserService).updateById(studentUser);
        verify(studentService).updateById(student);
    }

    @Test
    void shouldSanitizeFuturePlaceholderImportTimeInBatchList() {
        ImportBatch futureBatch = new ImportBatch();
        futureBatch.setId(1L);
        futureBatch.setBatchNo("IMP20260820001");
        futureBatch.setImportTime(LocalDateTime.now().plusMonths(3));
        futureBatch.setCreateTime(LocalDateTime.now().minusHours(2));
        futureBatch.setUpdateTime(LocalDateTime.now().minusHours(1));

        Page<ImportBatch> page = new Page<>(1, 10);
        page.setRecords(Collections.singletonList(futureBatch));
        page.setTotal(1);
        when(importBatchService.page(any(Page.class), any())).thenReturn(page);

        PageResult<ImportBatch> result = service.getImportBatches(new ImportBatchQueryDTO());

        assertThat(result.getRecords()).hasSize(1);
        assertThat(result.getRecords().get(0).getImportTime()).isEqualTo(futureBatch.getUpdateTime());
        assertThat(result.getRecords().get(0).getImportTime()).isBefore(LocalDateTime.now().plusDays(2));
    }

    @Test
    void shouldNormalizeWhitespaceInUserKeywordSearch() {
        SysUser studentUser = buildUser(2L, "student001", "韩沐辰", "STUDENT");
        Page<SysUser> userPage = new Page<>(1, 10);
        userPage.setRecords(Collections.singletonList(studentUser));
        userPage.setTotal(1);
        when(sysUserService.page(any(Page.class), any())).thenReturn(userPage);

        Student student = new Student();
        student.setId(20L);
        student.setUserId(2L);
        student.setAdmissionNo("ADM20269999");
        student.setStudentNo("202611049999");
        when(studentService.list(any(Wrapper.class))).thenReturn(Collections.singletonList(student));
        when(checkinStatusService.list(any(Wrapper.class))).thenReturn(Collections.emptyList());

        UserQueryDTO queryDTO = new UserQueryDTO();
        queryDTO.setKeyword("  韩 沐辰  ");
        service.getUsers(queryDTO);

        assertThat(queryDTO.getKeyword()).isEqualTo("韩沐辰");
    }

    @Test
    void shouldOnlyUpdateStudentUsernameInUserManagement() {
        SysUser studentUser = buildUser(2L, "student001", "韩沐辰", "STUDENT");
        studentUser.setPhone("13800000001");
        studentUser.setEmail("student-old@example.com");
        studentUser.setStatus(1);
        studentUser.setRemark("old remark");

        Student student = new Student();
        student.setId(20L);
        student.setUserId(2L);
        student.setAdmissionNo("ADM20269999");
        student.setStudentNo("202611049999");
        student.setName("韩沐辰");
        student.setStatus(1);
        student.setRemark("student remark");

        when(sysUserService.getById(2L)).thenReturn(studentUser);
        when(studentService.getOne(any())).thenReturn(student);
        when(sysUserService.count(any())).thenReturn(0L);
        when(studentService.count(any())).thenReturn(0L, 0L);

        AdminUserUpdateDTO dto = new AdminUserUpdateDTO();
        dto.setUsername("student_renamed");
        dto.setRealName("新姓名");
        dto.setPhone("13900000000");
        dto.setEmail("student-new@example.com");
        dto.setStatus(0);
        dto.setRemark("new remark");

        service.updateUser(2L, dto);

        assertThat(studentUser.getUsername()).isEqualTo("student_renamed");
        assertThat(studentUser.getRealName()).isEqualTo("韩沐辰");
        assertThat(studentUser.getPhone()).isEqualTo("13800000001");
        assertThat(studentUser.getEmail()).isEqualTo("student-old@example.com");
        assertThat(studentUser.getStatus()).isEqualTo(1);
        assertThat(studentUser.getRemark()).isEqualTo("old remark");
        assertThat(student.getAdmissionNo()).isEqualTo("ADM20269999");
        assertThat(student.getStudentNo()).isEqualTo("202611049999");

        verify(sysUserService).updateById(studentUser);
        verify(studentService, never()).updateById(any());
        verify(counselorService, never()).getOne(any());
    }

    @Test
    void shouldRejectStudentUsernameUpdateWhenUsernameAlreadyExists() {
        SysUser studentUser = buildUser(2L, "student001", "韩沐辰", "STUDENT");

        when(sysUserService.getById(2L)).thenReturn(studentUser);
        when(studentService.getOne(any())).thenReturn(new Student());
        when(sysUserService.count(any())).thenReturn(1L);

        AdminUserUpdateDTO dto = new AdminUserUpdateDTO();
        dto.setUsername("existing_user");
        dto.setRealName("韩沐辰");

        assertThatThrownBy(() -> service.updateUser(2L, dto))
                .isInstanceOf(ImportRowException.class)
                .hasMessage("登录账号已存在：existing_user");

        verify(sysUserService, never()).updateById(any());
    }

    @Test
    void shouldRejectStudentUsernameUpdateWhenConflictingWithAdmissionNo() {
        SysUser studentUser = buildUser(2L, "student001", "韩沐辰", "STUDENT");
        Student student = new Student();
        student.setId(20L);
        student.setUserId(2L);

        when(sysUserService.getById(2L)).thenReturn(studentUser);
        when(studentService.getOne(any())).thenReturn(student);
        when(sysUserService.count(any())).thenReturn(0L);
        when(studentService.count(any())).thenReturn(1L);

        AdminUserUpdateDTO dto = new AdminUserUpdateDTO();
        dto.setUsername("ADM20261234");
        dto.setRealName("韩沐辰");

        assertThatThrownBy(() -> service.updateUser(2L, dto))
                .isInstanceOf(ImportRowException.class)
                .hasMessage("登录账号不能与其他学生录取编号重复：ADM20261234");

        verify(sysUserService, never()).updateById(any());
    }

    @Test
    void shouldRejectStudentUsernameUpdateWhenConflictingWithStudentNo() {
        SysUser studentUser = buildUser(2L, "student001", "韩沐辰", "STUDENT");
        Student student = new Student();
        student.setId(20L);
        student.setUserId(2L);

        when(sysUserService.getById(2L)).thenReturn(studentUser);
        when(studentService.getOne(any())).thenReturn(student);
        when(sysUserService.count(any())).thenReturn(0L);
        when(studentService.count(any())).thenReturn(0L, 1L);

        AdminUserUpdateDTO dto = new AdminUserUpdateDTO();
        dto.setUsername("202611049999");
        dto.setRealName("韩沐辰");

        assertThatThrownBy(() -> service.updateUser(2L, dto))
                .isInstanceOf(ImportRowException.class)
                .hasMessage("登录账号不能与其他学生学号重复：202611049999");

        verify(sysUserService, never()).updateById(any());
    }

    @Test
    void shouldKeepCounselorUpdateBehaviorUnchanged() {
        SysUser counselorUser = buildUser(3L, "counselor001", "王老师", "COUNSELOR");
        counselorUser.setPhone("13800000002");
        counselorUser.setEmail("old-counselor@example.com");
        counselorUser.setStatus(1);
        counselorUser.setRemark("old remark");

        Counselor counselor = new Counselor();
        counselor.setId(30L);
        counselor.setUserId(3L);
        counselor.setCounselorNo("T20260509001");
        counselor.setName("王老师");
        counselor.setPhone("13800000002");
        counselor.setEmail("old-counselor@example.com");
        counselor.setStatus(1);
        counselor.setRemark("old remark");

        when(sysUserService.getById(3L)).thenReturn(counselorUser);
        when(sysUserService.count(any())).thenReturn(0L);
        when(counselorService.getOne(any())).thenReturn(counselor);

        AdminUserUpdateDTO dto = new AdminUserUpdateDTO();
        dto.setUsername("counselor002");
        dto.setRealName("王老师-新");
        dto.setPhone("13900000002");
        dto.setEmail("new-counselor@example.com");
        dto.setStatus(0);
        dto.setRemark("new remark");

        service.updateUser(3L, dto);

        assertThat(counselorUser.getUsername()).isEqualTo("counselor002");
        assertThat(counselorUser.getRealName()).isEqualTo("王老师-新");
        assertThat(counselorUser.getPhone()).isEqualTo("13900000002");
        assertThat(counselorUser.getEmail()).isEqualTo("new-counselor@example.com");
        assertThat(counselorUser.getStatus()).isEqualTo(0);
        assertThat(counselorUser.getRemark()).isEqualTo("new remark");
        assertThat(counselor.getName()).isEqualTo("王老师-新");
        assertThat(counselor.getPhone()).isEqualTo("13900000002");
        assertThat(counselor.getEmail()).isEqualTo("new-counselor@example.com");
        assertThat(counselor.getStatus()).isEqualTo(0);
        assertThat(counselor.getRemark()).isEqualTo("new remark");

        verify(sysUserService).updateById(counselorUser);
        verify(counselorService).updateById(counselor);
        verify(studentService, never()).updateById(any());
        verify(studentService, never()).getOne(any());
        verify(sysUserService, times(1)).count(any());
        verify(studentService, times(2)).count(any());
    }

    private SysUser buildUser(Long id, String username, String realName, String role) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setUsername(username);
        user.setRealName(realName);
        user.setRole(role);
        user.setStatus(1);
        return user;
    }
}
