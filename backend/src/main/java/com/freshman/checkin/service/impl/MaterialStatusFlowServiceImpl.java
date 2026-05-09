package com.freshman.checkin.service.impl;

import com.freshman.checkin.entity.CheckinStatus;
import com.freshman.checkin.service.CheckinStatusService;
import com.freshman.checkin.service.MaterialStatusFlowService;
import com.freshman.checkin.vo.StudentMaterialVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class MaterialStatusFlowServiceImpl implements MaterialStatusFlowService {

    private final StudentDataAssembler studentDataAssembler;
    private final CheckinStatusService checkinStatusService;
    private final MaterialProgressPolicy materialProgressPolicy;

    public MaterialStatusFlowServiceImpl(StudentDataAssembler studentDataAssembler,
                                         CheckinStatusService checkinStatusService,
                                         MaterialProgressPolicy materialProgressPolicy) {
        this.studentDataAssembler = studentDataAssembler;
        this.checkinStatusService = checkinStatusService;
        this.materialProgressPolicy = materialProgressPolicy;
    }

    @Override
    public void refreshCheckinStatusForMaterials(Long studentId, Long operatorId) {
        CheckinStatus checkinStatus = studentDataAssembler.getCheckinStatusEntity(studentId);
        CheckinStatus originalStatus = CheckinStatusProgressSupport.copyOf(checkinStatus);
        List<StudentMaterialVO> requiredMaterials = studentDataAssembler.buildMaterials(studentId).stream()
                .filter(materialProgressPolicy::isRequiredMaterial)
                .collect(Collectors.toList());

        MaterialProgressPolicy.MaterialProgressSummary summary = materialProgressPolicy.evaluate(requiredMaterials);

        if (summary.isAllRequiredValid()) {
            checkinStatus.setMaterialCompleted(1);
            if (checkinStatus.getMaterialCompletedTime() == null) {
                checkinStatus.setMaterialCompletedTime(LocalDateTime.now());
            }
            if (operatorId != null) {
                checkinStatus.setMaterialOperatorId(operatorId);
            }
        } else {
            checkinStatus.setMaterialCompleted(0);
            checkinStatus.setMaterialCompletedTime(null);
            checkinStatus.setMaterialOperatorId(null);
        }

        if (summary.isAbnormal()) {
            checkinStatus.setAbnormalFlag(1);
            checkinStatus.setAbnormalReason(CheckinStatusProgressSupport.normalizeText(summary.getAbnormalReason()));
        } else {
            checkinStatus.setAbnormalFlag(0);
            checkinStatus.setAbnormalReason(null);
        }
        checkinStatus.setCurrentStep(CheckinStatusProgressSupport.resolveCurrentStep(checkinStatus));

        if (CheckinStatusProgressSupport.hasMaterialProgressChange(originalStatus, checkinStatus)) {
            checkinStatusService.updateById(checkinStatus);
        }
    }
}
