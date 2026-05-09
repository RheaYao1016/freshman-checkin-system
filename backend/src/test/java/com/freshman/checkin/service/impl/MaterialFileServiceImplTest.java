package com.freshman.checkin.service.impl;

import com.freshman.checkin.entity.CheckinStatus;
import com.freshman.checkin.service.CheckinStatusService;
import com.freshman.checkin.service.FileRecordService;
import com.freshman.checkin.service.MaterialStatusFlowService;
import com.freshman.checkin.service.MaterialTypeService;
import com.freshman.checkin.service.OperationLogHelper;
import com.freshman.checkin.service.StudentMaterialService;
import com.freshman.checkin.mapper.ClassCounselorMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MaterialFileServiceImplTest {

    private final StudentDataAssembler studentDataAssembler = mock(StudentDataAssembler.class);
    private final StudentMaterialService studentMaterialService = mock(StudentMaterialService.class);
    private final MaterialTypeService materialTypeService = mock(MaterialTypeService.class);
    private final FileRecordService fileRecordService = mock(FileRecordService.class);
    private final CheckinStatusService checkinStatusService = mock(CheckinStatusService.class);
    private final MaterialStatusFlowService materialStatusFlowService = mock(MaterialStatusFlowService.class);
    private final ClassCounselorMapper classCounselorMapper = mock(ClassCounselorMapper.class);
    private final OperationLogHelper operationLogHelper = mock(OperationLogHelper.class);

    @Test
    void shouldSkipResetMaterialCompletedWhenStatusAlreadyReset() {
        MaterialFileServiceImpl service = new MaterialFileServiceImpl(
                studentDataAssembler,
                studentMaterialService,
                materialTypeService,
                fileRecordService,
                checkinStatusService,
                materialStatusFlowService,
                classCounselorMapper,
                operationLogHelper,
                "upload"
        );

        CheckinStatus status = new CheckinStatus();
        status.setStudentId(6L);
        status.setInfoCompleted(1);
        status.setMaterialCompleted(0);
        status.setMaterialCompletedTime(null);
        status.setMaterialOperatorId(null);
        status.setCurrentStep("INFO_COMPLETED");
        when(studentDataAssembler.getCheckinStatusEntity(6L)).thenReturn(status);

        ReflectionTestUtils.invokeMethod(service, "resetMaterialCompleted", 6L);

        verify(checkinStatusService, never()).updateById(any(CheckinStatus.class));
    }
}
