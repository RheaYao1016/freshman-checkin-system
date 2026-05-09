package com.freshman.checkin.service.impl;

import com.freshman.checkin.common.ResultCode;
import com.freshman.checkin.dto.FinalCheckinDTO;
import com.freshman.checkin.dto.ItemIssueDTO;
import com.freshman.checkin.entity.CheckinStatus;
import com.freshman.checkin.entity.ItemIssueRecord;
import com.freshman.checkin.exception.BusinessException;
import com.freshman.checkin.mapper.CheckinStatusMapper;
import com.freshman.checkin.mapper.ItemIssueRecordMapper;
import com.freshman.checkin.mapper.StudentMapper;
import com.freshman.checkin.mapper.StudentMaterialMapper;
import com.freshman.checkin.service.CheckinStatusService;
import com.freshman.checkin.service.FileRecordService;
import com.freshman.checkin.service.IssuedItemTypeService;
import com.freshman.checkin.service.ItemIssueRecordService;
import com.freshman.checkin.service.MaterialReviewService;
import com.freshman.checkin.service.MaterialStatusFlowService;
import com.freshman.checkin.service.OperationLogHelper;
import com.freshman.checkin.service.StudentMaterialService;
import com.freshman.checkin.service.StudentService;
import com.freshman.checkin.vo.StudentMaterialVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminBusinessServiceImplTest {

    @TempDir
    Path tempDir;

    private final StudentMapper studentMapper = mock(StudentMapper.class);
    private final StudentDataAssembler studentDataAssembler = mock(StudentDataAssembler.class);
    private final StudentMaterialService studentMaterialService = mock(StudentMaterialService.class);
    private final StudentMaterialMapper studentMaterialMapper = mock(StudentMaterialMapper.class);
    private final MaterialReviewService materialReviewService = mock(MaterialReviewService.class);
    private final CheckinStatusService checkinStatusService = mock(CheckinStatusService.class);
    private final CheckinStatusMapper checkinStatusMapper = mock(CheckinStatusMapper.class);
    private final ItemIssueRecordService itemIssueRecordService = mock(ItemIssueRecordService.class);
    private final ItemIssueRecordMapper itemIssueRecordMapper = mock(ItemIssueRecordMapper.class);
    private final IssuedItemTypeService issuedItemTypeService = mock(IssuedItemTypeService.class);
    private final StudentService studentService = mock(StudentService.class);
    private final MaterialStatusFlowService materialStatusFlowService = mock(MaterialStatusFlowService.class);
    private final OperationLogHelper operationLogHelper = mock(OperationLogHelper.class);

    private AdminBusinessServiceImpl service;

    @BeforeEach
    void setUp() {
        FileRecordService fileRecordService = mock(FileRecordService.class);
        MaterialProgressPolicy materialProgressPolicy = new MaterialProgressPolicy(fileRecordService, tempDir.toString());
        service = new AdminBusinessServiceImpl(
                studentMapper,
                studentDataAssembler,
                studentMaterialService,
                studentMaterialMapper,
                materialReviewService,
                checkinStatusService,
                checkinStatusMapper,
                itemIssueRecordService,
                itemIssueRecordMapper,
                issuedItemTypeService,
                studentService,
                materialStatusFlowService,
                materialProgressPolicy,
                operationLogHelper
        );
        doNothing().when(materialStatusFlowService).refreshCheckinStatusForMaterials(anyLong(), anyLong());
    }

    @Test
    void shouldAllowConfirmPayWhenApprovedOnlineFileIsMissing() {
        Long studentId = 101L;
        when(studentDataAssembler.getCheckinStatusEntity(studentId)).thenReturn(buildStatus(1, 0, 1, 9001L, 0, 0, 0, 0, 0));
        when(studentDataAssembler.buildMaterials(studentId)).thenReturn(Collections.singletonList(buildMissingFileMaterial()));
        when(checkinStatusMapper.confirmPay(studentId, 1L)).thenReturn(1);

        service.confirmPay(studentId, 1L, "admin", "ADMIN");

        verify(checkinStatusMapper).confirmPay(studentId, 1L);
    }

    @Test
    void shouldRejectConfirmPayWhenStudentHasNotSubmittedProof() {
        Long studentId = 106L;
        when(studentDataAssembler.getCheckinStatusEntity(studentId)).thenReturn(buildStatus(1, 0, 0, null, 0, 0, 0, 0, 0));
        when(studentDataAssembler.buildMaterials(studentId)).thenReturn(Collections.singletonList(buildMissingFileMaterial()));

        assertThatThrownBy(() -> service.confirmPay(studentId, 1L, "admin", "ADMIN"))
                .isInstanceOf(BusinessException.class)
                .satisfies(error -> {
                    BusinessException ex = (BusinessException) error;
                    assertThat(ex.getResultCode()).isEqualTo(ResultCode.BUSINESS_ERROR);
                    assertThat(ex.getMessage()).isEqualTo("当前不能确认缴费，学生尚未提交缴费凭证");
                });

        verify(checkinStatusMapper, never()).confirmPay(studentId, 1L);
    }

    @Test
    void shouldAllowConfirmRegisterWhenApprovedOnlineFileIsMissing() {
        Long studentId = 102L;
        when(studentDataAssembler.getCheckinStatusEntity(studentId)).thenReturn(buildStatus(1, 1, 1, 9001L, 1, 0, 0, 0, 0));
        when(studentDataAssembler.buildMaterials(studentId)).thenReturn(Collections.singletonList(buildMissingFileMaterial()));
        when(checkinStatusMapper.confirmRegister(studentId, 1L)).thenReturn(1);

        service.confirmRegister(studentId, 1L, "admin", "ADMIN");

        verify(checkinStatusMapper).confirmRegister(studentId, 1L);
    }

    @Test
    void shouldAllowIssueItemWhenApprovedOnlineFileIsMissing() {
        Long studentId = 103L;
        ItemIssueRecord issueRecord = new ItemIssueRecord();
        issueRecord.setId(7001L);
        issueRecord.setStudentId(studentId);
        issueRecord.setItemTypeId(8001L);
        issueRecord.setVersion(1);
        when(itemIssueRecordService.getById(7001L)).thenReturn(issueRecord);
        CheckinStatus status = buildStatus(1, 1, 1, 9001L, 1, 1, 0, 0, 0);
        status.setCurrentStep("REGISTERED");
        when(studentDataAssembler.getCheckinStatusEntity(studentId)).thenReturn(status);
        when(studentDataAssembler.buildMaterials(studentId)).thenReturn(Collections.singletonList(buildMissingFileMaterial()));
        com.freshman.checkin.entity.IssuedItemType itemType = new com.freshman.checkin.entity.IssuedItemType();
        itemType.setId(8001L);
        itemType.setNeedIdentifier(0);
        when(issuedItemTypeService.getById(8001L)).thenReturn(itemType);
        when(itemIssueRecordMapper.conditionalIssue(7001L, null, 1L, null, 1)).thenReturn(1);
        com.freshman.checkin.vo.StudentIssuedItemVO issuedItemVO = new com.freshman.checkin.vo.StudentIssuedItemVO();
        issuedItemVO.setDefaultRequired(1);
        issuedItemVO.setIssueStatus("ISSUED");
        when(studentDataAssembler.buildIssuedItems(studentId)).thenReturn(Collections.singletonList(issuedItemVO));

        service.issueItem(7001L, new ItemIssueDTO(), 1L, "admin", "ADMIN");

        verify(itemIssueRecordMapper).conditionalIssue(7001L, null, 1L, null, 1);
    }

    @Test
    void shouldAllowFinalCheckinWhenApprovedOnlineFileIsMissing() {
        Long studentId = 104L;
        when(studentDataAssembler.getCheckinStatusEntity(studentId)).thenReturn(buildStatus(1, 1, 1, 9001L, 1, 1, 1, 0, 0));
        when(studentDataAssembler.buildMaterials(studentId)).thenReturn(Collections.singletonList(buildMissingFileMaterial()));

        FinalCheckinDTO dto = new FinalCheckinDTO();
        dto.setVersion(3);
        when(checkinStatusMapper.finalCheckin(studentId, 1L, 3, null)).thenReturn(1);

        service.finalCheckin(studentId, dto, 1L, "admin", "ADMIN");

        verify(materialStatusFlowService).refreshCheckinStatusForMaterials(studentId, null);
        verify(checkinStatusMapper).finalCheckin(studentId, 1L, 3, null);
    }

    @Test
    void shouldIgnoreStaleAbnormalFlagWhenMaterialsAreNowValidForIssue() {
        Long studentId = 105L;
        ItemIssueRecord issueRecord = new ItemIssueRecord();
        issueRecord.setId(7002L);
        issueRecord.setStudentId(studentId);
        issueRecord.setItemTypeId(8002L);
        issueRecord.setVersion(2);
        when(itemIssueRecordService.getById(7002L)).thenReturn(issueRecord);

        CheckinStatus status = buildStatus(1, 1, 1, 9001L, 1, 1, 0, 0, 1);
        status.setAbnormalReason("近期免冠证件照已审核通过，但关联文件缺失，请重新上传");
        status.setCurrentStep("REGISTERED");
        when(studentDataAssembler.getCheckinStatusEntity(studentId)).thenReturn(status);
        when(studentDataAssembler.buildMaterials(studentId)).thenReturn(Collections.singletonList(buildMissingFileMaterial()));

        com.freshman.checkin.entity.IssuedItemType itemType = new com.freshman.checkin.entity.IssuedItemType();
        itemType.setId(8002L);
        itemType.setNeedIdentifier(0);
        when(issuedItemTypeService.getById(8002L)).thenReturn(itemType);
        when(itemIssueRecordMapper.conditionalIssue(7002L, null, 1L, null, 2)).thenReturn(1);
        com.freshman.checkin.vo.StudentIssuedItemVO issuedItemVO = new com.freshman.checkin.vo.StudentIssuedItemVO();
        issuedItemVO.setDefaultRequired(1);
        issuedItemVO.setIssueStatus("ISSUED");
        when(studentDataAssembler.buildIssuedItems(studentId)).thenReturn(Collections.singletonList(issuedItemVO));

        service.issueItem(7002L, new ItemIssueDTO(), 1L, "admin", "ADMIN");

        verify(itemIssueRecordMapper).conditionalIssue(7002L, null, 1L, null, 2);
    }

    @Test
    void shouldSkipCheckinStatusUpdateWhenItemsAlreadyIssued() {
        Long studentId = 107L;
        ItemIssueRecord issueRecord = new ItemIssueRecord();
        issueRecord.setId(7003L);
        issueRecord.setStudentId(studentId);
        issueRecord.setItemTypeId(8003L);
        issueRecord.setVersion(1);
        when(itemIssueRecordService.getById(7003L)).thenReturn(issueRecord);

        CheckinStatus status = buildStatus(1, 1, 1, 9001L, 1, 1, 1, 0, 0);
        status.setItemsIssuedTime(java.time.LocalDateTime.of(2026, 5, 2, 11, 0));
        status.setItemsOperatorId(9L);
        status.setCurrentStep("ITEMS_ISSUED");
        when(studentDataAssembler.getCheckinStatusEntity(studentId)).thenReturn(status);
        when(studentDataAssembler.buildMaterials(studentId)).thenReturn(Collections.singletonList(buildMissingFileMaterial()));
        com.freshman.checkin.entity.IssuedItemType itemType = new com.freshman.checkin.entity.IssuedItemType();
        itemType.setId(8003L);
        itemType.setNeedIdentifier(0);
        when(issuedItemTypeService.getById(8003L)).thenReturn(itemType);
        when(itemIssueRecordMapper.conditionalIssue(7003L, null, 1L, null, 1)).thenReturn(1);
        com.freshman.checkin.vo.StudentIssuedItemVO issuedItemVO = new com.freshman.checkin.vo.StudentIssuedItemVO();
        issuedItemVO.setDefaultRequired(1);
        issuedItemVO.setIssueStatus("ISSUED");
        when(studentDataAssembler.buildIssuedItems(studentId)).thenReturn(Collections.singletonList(issuedItemVO));

        service.issueItem(7003L, new ItemIssueDTO(), 1L, "admin", "ADMIN");

        verify(checkinStatusService, never()).updateById(status);
    }

    @Test
    void shouldReturnAlreadyFinishedWhenFinalCheckinIsRepeated() {
        Long studentId = 108L;
        CheckinStatus status = buildStatus(1, 1, 1, 9001L, 1, 1, 1, 1, 0);
        status.setVersion(4);
        when(studentDataAssembler.getCheckinStatusEntity(studentId)).thenReturn(status);
        when(studentDataAssembler.buildMaterials(studentId)).thenReturn(Collections.singletonList(buildMissingFileMaterial()));
        when(checkinStatusMapper.finalCheckin(studentId, 1L, 3, null)).thenReturn(0);

        FinalCheckinDTO dto = new FinalCheckinDTO();
        dto.setVersion(3);

        assertThatThrownBy(() -> service.finalCheckin(studentId, dto, 1L, "admin", "ADMIN"))
                .isInstanceOf(BusinessException.class)
                .satisfies(error -> {
                    BusinessException ex = (BusinessException) error;
                    assertThat(ex.getResultCode()).isEqualTo(ResultCode.BUSINESS_ERROR);
                    assertThat(ex.getMessage()).isEqualTo("该学生已完成最终报到");
                });

        verify(materialStatusFlowService).refreshCheckinStatusForMaterials(studentId, null);
        verify(checkinStatusMapper, times(1)).finalCheckin(studentId, 1L, 3, null);
    }

    private CheckinStatus buildStatus(int infoCompleted,
                                      int materialCompleted,
                                      int paymentSubmitted,
                                      Long paymentProofFileId,
                                      int paid,
                                      int registered,
                                      int itemsIssued,
                                      int finalChecked,
                                      int abnormalFlag) {
        CheckinStatus status = new CheckinStatus();
        status.setInfoCompleted(infoCompleted);
        status.setMaterialCompleted(materialCompleted);
        status.setPaymentSubmitted(paymentSubmitted);
        status.setPaymentProofFileId(paymentProofFileId);
        status.setPaid(paid);
        status.setRegistered(registered);
        status.setItemsIssued(itemsIssued);
        status.setFinalChecked(finalChecked);
        status.setAbnormalFlag(abnormalFlag);
        status.setVersion(3);
        return status;
    }

    private StudentMaterialVO buildMissingFileMaterial() {
        StudentMaterialVO material = new StudentMaterialVO();
        material.setStudentMaterialId(1L);
        material.setMaterialName("近期免冠证件照");
        material.setSubmitMode("ONLINE");
        material.setMaterialStatus("APPROVED");
        material.setRequiredFlag(1);
        material.setLatestFileId(9001L);
        return material;
    }
}
