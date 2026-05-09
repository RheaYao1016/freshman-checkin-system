package com.freshman.checkin.service.impl;

import com.freshman.checkin.common.ResultCode;
import com.freshman.checkin.dto.StudentProfileUpdateDTO;
import com.freshman.checkin.entity.CheckinStatus;
import com.freshman.checkin.entity.FileRecord;
import com.freshman.checkin.entity.Student;
import com.freshman.checkin.entity.StudentDetail;
import com.freshman.checkin.exception.BusinessException;
import com.freshman.checkin.service.CheckinStatusService;
import com.freshman.checkin.service.FileRecordService;
import com.freshman.checkin.service.OperationLogHelper;
import com.freshman.checkin.service.StudentDetailService;
import com.freshman.checkin.service.SysUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentPortalServiceImplTest {

    @TempDir
    Path tempDir;

    private final StudentDataAssembler studentDataAssembler = mock(StudentDataAssembler.class);
    private final StudentDetailService studentDetailService = mock(StudentDetailService.class);
    private final CheckinStatusService checkinStatusService = mock(CheckinStatusService.class);
    private final SysUserService sysUserService = mock(SysUserService.class);
    private final OperationLogHelper operationLogHelper = mock(OperationLogHelper.class);
    private final FileRecordService fileRecordService = mock(FileRecordService.class);

    private StudentPortalServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new StudentPortalServiceImpl(
                studentDataAssembler,
                studentDetailService,
                checkinStatusService,
                sysUserService,
                operationLogHelper,
                fileRecordService,
                tempDir.toString()
        );
    }

    @Test
    void shouldSubmitPaymentProofBeforeAdminConfirmation() throws Exception {
        Student student = new Student();
        student.setId(10L);
        student.setAdmissionNo("ADM20269999");
        CheckinStatus status = new CheckinStatus();
        status.setStudentId(10L);
        status.setPaid(0);
        when(studentDataAssembler.getStudentByUserId(5L)).thenReturn(student);
        when(studentDataAssembler.getCheckinStatusEntity(10L)).thenReturn(status);
        when(fileRecordService.save(any(FileRecord.class))).thenAnswer(invocation -> {
            FileRecord record = invocation.getArgument(0);
            record.setId(88L);
            return true;
        });

        MockMultipartFile file = new MockMultipartFile("file", "proof.pdf", "application/pdf", "demo".getBytes());
        service.submitPayment(5L, file, "  现场缴费单  ");

        ArgumentCaptor<FileRecord> fileCaptor = ArgumentCaptor.forClass(FileRecord.class);
        verify(fileRecordService).save(fileCaptor.capture());
        assertThat(fileCaptor.getValue().getFileType()).isEqualTo("PAYMENT_PROOF");
        assertThat(fileCaptor.getValue().getRemark()).isEqualTo("现场缴费单");
        assertThat(Files.exists(tempDir.resolve(fileCaptor.getValue().getFilePath()))).isTrue();

        verify(checkinStatusService).updateById(status);
        assertThat(status.getPaymentSubmitted()).isEqualTo(1);
        assertThat(status.getPaymentProofFileId()).isEqualTo(88L);
        assertThat(status.getPaymentProofNote()).isEqualTo("现场缴费单");
        assertThat(status.getPaymentSubmittedTime()).isNotNull();
    }

    @Test
    void shouldSkipCheckinStatusUpdateWhenProfileProgressDoesNotChange() {
        Student student = new Student();
        student.setId(10L);
        StudentDetail detail = new StudentDetail();
        CheckinStatus status = new CheckinStatus();
        status.setStudentId(10L);
        status.setInfoCompleted(1);
        status.setInfoCompletedTime(LocalDateTime.of(2026, 5, 1, 9, 0));
        status.setCurrentStep("INFO_COMPLETED");

        StudentProfileUpdateDTO dto = new StudentProfileUpdateDTO();
        dto.setPhone("13800010001");
        dto.setFamilyAddress("河北省秦皇岛市海港区1号");
        dto.setEmergencyContactName("张父");
        dto.setEmergencyContactPhone("13910000001");

        when(studentDataAssembler.getStudentByUserId(5L)).thenReturn(student);
        when(studentDataAssembler.getStudentDetailEntity(10L)).thenReturn(detail);
        when(studentDataAssembler.getCheckinStatusEntity(10L)).thenReturn(status);

        service.updateProfile(5L, dto, 5L);

        verify(checkinStatusService, never()).updateById(any(CheckinStatus.class));
    }

    @Test
    void shouldRejectWithdrawAfterPaymentConfirmed() {
        Student student = new Student();
        student.setId(10L);
        student.setAdmissionNo("ADM20269999");
        CheckinStatus status = new CheckinStatus();
        status.setStudentId(10L);
        status.setPaid(1);
        status.setPaymentSubmitted(1);
        when(studentDataAssembler.getStudentByUserId(5L)).thenReturn(student);
        when(studentDataAssembler.getCheckinStatusEntity(10L)).thenReturn(status);

        assertThatThrownBy(() -> service.withdrawPayment(5L))
                .isInstanceOf(BusinessException.class)
                .satisfies(error -> {
                    BusinessException ex = (BusinessException) error;
                    assertThat(ex.getResultCode()).isEqualTo(ResultCode.BUSINESS_ERROR);
                    assertThat(ex.getMessage()).isEqualTo("该学生已完成缴费确认，不能撤回凭证");
                });

        verify(checkinStatusService, never()).updateById(any(CheckinStatus.class));
    }
}
