package com.freshman.checkin.service.impl;

import com.freshman.checkin.entity.CheckinStatus;
import com.freshman.checkin.service.CheckinStatusService;
import com.freshman.checkin.vo.StudentMaterialVO;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MaterialStatusFlowServiceImplTest {

    private final StudentDataAssembler studentDataAssembler = mock(StudentDataAssembler.class);
    private final CheckinStatusService checkinStatusService = mock(CheckinStatusService.class);
    private final MaterialProgressPolicy materialProgressPolicy = mock(MaterialProgressPolicy.class);

    @Test
    void shouldSkipUpdateWhenMaterialStatusDoesNotChange() {
        MaterialStatusFlowServiceImpl service = new MaterialStatusFlowServiceImpl(
                studentDataAssembler,
                checkinStatusService,
                materialProgressPolicy
        );
        CheckinStatus status = new CheckinStatus();
        status.setStudentId(2L);
        status.setMaterialCompleted(1);
        status.setMaterialCompletedTime(LocalDateTime.of(2026, 5, 2, 10, 26));
        status.setMaterialOperatorId(1L);
        status.setAbnormalFlag(0);
        status.setAbnormalReason(null);
        status.setPaid(1);
        status.setRegistered(1);
        status.setItemsIssued(1);
        status.setCurrentStep("ITEMS_ISSUED");

        StudentMaterialVO material = new StudentMaterialVO();
        MaterialProgressPolicy.MaterialProgressSummary summary = new MaterialProgressPolicy.MaterialProgressSummary();
        summary.setAllRequiredValid(true);
        summary.setAbnormal(false);

        when(studentDataAssembler.getCheckinStatusEntity(2L)).thenReturn(status);
        when(studentDataAssembler.buildMaterials(2L)).thenReturn(Collections.singletonList(material));
        when(materialProgressPolicy.isRequiredMaterial(any(StudentMaterialVO.class))).thenReturn(true);
        when(materialProgressPolicy.evaluate(any())).thenReturn(summary);

        service.refreshCheckinStatusForMaterials(2L, null);

        verify(checkinStatusService, never()).updateById(any(CheckinStatus.class));
    }

    @Test
    void shouldTreatBlankAbnormalReasonAsNoChange() {
        MaterialStatusFlowServiceImpl service = new MaterialStatusFlowServiceImpl(
                studentDataAssembler,
                checkinStatusService,
                materialProgressPolicy
        );
        CheckinStatus status = new CheckinStatus();
        status.setStudentId(8L);
        status.setInfoCompleted(1);
        status.setMaterialCompleted(1);
        status.setMaterialCompletedTime(LocalDateTime.of(2026, 5, 2, 10, 26));
        status.setAbnormalFlag(0);
        status.setAbnormalReason("   ");
        status.setCurrentStep("MATERIAL_COMPLETED");

        StudentMaterialVO material = new StudentMaterialVO();
        MaterialProgressPolicy.MaterialProgressSummary summary = new MaterialProgressPolicy.MaterialProgressSummary();
        summary.setAllRequiredValid(true);
        summary.setAbnormal(false);

        when(studentDataAssembler.getCheckinStatusEntity(8L)).thenReturn(status);
        when(studentDataAssembler.buildMaterials(8L)).thenReturn(Collections.singletonList(material));
        when(materialProgressPolicy.isRequiredMaterial(any(StudentMaterialVO.class))).thenReturn(true);
        when(materialProgressPolicy.evaluate(any())).thenReturn(summary);

        service.refreshCheckinStatusForMaterials(8L, null);

        verify(checkinStatusService, never()).updateById(any(CheckinStatus.class));
    }

    @Test
    void shouldUpdateWhenMaterialStatusChanges() {
        MaterialStatusFlowServiceImpl service = new MaterialStatusFlowServiceImpl(
                studentDataAssembler,
                checkinStatusService,
                materialProgressPolicy
        );
        CheckinStatus status = new CheckinStatus();
        status.setStudentId(3L);
        status.setMaterialCompleted(0);
        status.setMaterialCompletedTime(null);
        status.setMaterialOperatorId(null);
        status.setAbnormalFlag(1);
        status.setAbnormalReason("录取通知书： 待补交");
        status.setCurrentStep("ABNORMAL");

        StudentMaterialVO material = new StudentMaterialVO();
        MaterialProgressPolicy.MaterialProgressSummary summary = new MaterialProgressPolicy.MaterialProgressSummary();
        summary.setAllRequiredValid(true);
        summary.setAbnormal(false);

        when(studentDataAssembler.getCheckinStatusEntity(3L)).thenReturn(status);
        when(studentDataAssembler.buildMaterials(3L)).thenReturn(Collections.singletonList(material));
        when(materialProgressPolicy.isRequiredMaterial(any(StudentMaterialVO.class))).thenReturn(true);
        when(materialProgressPolicy.evaluate(any())).thenReturn(summary);

        service.refreshCheckinStatusForMaterials(3L, 9L);

        verify(checkinStatusService).updateById(status);
    }
}
