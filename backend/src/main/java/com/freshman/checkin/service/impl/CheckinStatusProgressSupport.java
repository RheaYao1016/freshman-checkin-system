package com.freshman.checkin.service.impl;

import com.freshman.checkin.constant.CheckinStepConstants;
import com.freshman.checkin.entity.CheckinStatus;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Objects;

final class CheckinStatusProgressSupport {

    private CheckinStatusProgressSupport() {
    }

    static String normalizeText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    static String resolveCurrentStep(CheckinStatus status) {
        if (Objects.equals(status.getAbnormalFlag(), 1)) {
            return CheckinStepConstants.ABNORMAL;
        }
        if (Objects.equals(status.getFinalChecked(), 1)) {
            return CheckinStepConstants.FINISHED;
        }
        if (Objects.equals(status.getItemsIssued(), 1)) {
            return CheckinStepConstants.ITEMS_ISSUED;
        }
        if (Objects.equals(status.getRegistered(), 1)) {
            return CheckinStepConstants.REGISTERED;
        }
        if (Objects.equals(status.getPaid(), 1)) {
            return CheckinStepConstants.PAID;
        }
        if (Objects.equals(status.getMaterialCompleted(), 1)) {
            return CheckinStepConstants.MATERIAL_COMPLETED;
        }
        if (Objects.equals(status.getInfoCompleted(), 1)) {
            return CheckinStepConstants.INFO_COMPLETED;
        }
        return CheckinStepConstants.NOT_STARTED;
    }

    static boolean hasMaterialProgressChange(CheckinStatus before, CheckinStatus after) {
        return !Objects.equals(before.getMaterialCompleted(), after.getMaterialCompleted())
                || !Objects.equals(before.getMaterialCompletedTime(), after.getMaterialCompletedTime())
                || !Objects.equals(before.getMaterialOperatorId(), after.getMaterialOperatorId())
                || !Objects.equals(before.getAbnormalFlag(), after.getAbnormalFlag())
                || !Objects.equals(normalizeText(before.getAbnormalReason()), normalizeText(after.getAbnormalReason()))
                || !Objects.equals(resolveCurrentStep(before), resolveCurrentStep(after));
    }

    static boolean hasInfoProgressChange(CheckinStatus before, CheckinStatus after) {
        return !Objects.equals(before.getInfoCompleted(), after.getInfoCompleted())
                || !Objects.equals(before.getInfoCompletedTime(), after.getInfoCompletedTime())
                || !Objects.equals(resolveCurrentStep(before), resolveCurrentStep(after));
    }

    static boolean hasPaymentSubmissionChange(CheckinStatus before, CheckinStatus after) {
        return !Objects.equals(before.getPaymentSubmitted(), after.getPaymentSubmitted())
                || !Objects.equals(before.getPaymentSubmittedTime(), after.getPaymentSubmittedTime())
                || !Objects.equals(before.getPaymentProofFileId(), after.getPaymentProofFileId())
                || !Objects.equals(normalizeText(before.getPaymentProofNote()), normalizeText(after.getPaymentProofNote()));
    }

    static boolean hasItemsIssuedChange(CheckinStatus before, CheckinStatus after) {
        return !Objects.equals(before.getItemsIssued(), after.getItemsIssued())
                || !Objects.equals(before.getItemsIssuedTime(), after.getItemsIssuedTime())
                || !Objects.equals(before.getItemsOperatorId(), after.getItemsOperatorId())
                || !Objects.equals(resolveCurrentStep(before), resolveCurrentStep(after));
    }

    static CheckinStatus copyOf(CheckinStatus source) {
        CheckinStatus copy = new CheckinStatus();
        copy.setId(source.getId());
        copy.setStudentId(source.getStudentId());
        copy.setInfoCompleted(source.getInfoCompleted());
        copy.setInfoCompletedTime(source.getInfoCompletedTime());
        copy.setMaterialCompleted(source.getMaterialCompleted());
        copy.setMaterialCompletedTime(source.getMaterialCompletedTime());
        copy.setMaterialOperatorId(source.getMaterialOperatorId());
        copy.setPaymentSubmitted(source.getPaymentSubmitted());
        copy.setPaymentSubmittedTime(source.getPaymentSubmittedTime());
        copy.setPaymentProofFileId(source.getPaymentProofFileId());
        copy.setPaymentProofNote(source.getPaymentProofNote());
        copy.setPaid(source.getPaid());
        copy.setPaidTime(source.getPaidTime());
        copy.setPaidOperatorId(source.getPaidOperatorId());
        copy.setRegistered(source.getRegistered());
        copy.setRegisteredTime(source.getRegisteredTime());
        copy.setRegisteredOperatorId(source.getRegisteredOperatorId());
        copy.setItemsIssued(source.getItemsIssued());
        copy.setItemsIssuedTime(source.getItemsIssuedTime());
        copy.setItemsOperatorId(source.getItemsOperatorId());
        copy.setFinalChecked(source.getFinalChecked());
        copy.setFinalCheckedTime(source.getFinalCheckedTime());
        copy.setFinalOperatorId(source.getFinalOperatorId());
        copy.setCurrentStep(source.getCurrentStep());
        copy.setAbnormalFlag(source.getAbnormalFlag());
        copy.setAbnormalReason(source.getAbnormalReason());
        copy.setRemark(source.getRemark());
        copy.setVersion(source.getVersion());
        copy.setCreateTime(source.getCreateTime());
        copy.setUpdateTime(source.getUpdateTime());
        return copy;
    }

    static LocalDateTime resolveCompletedTime(Integer completedFlag, LocalDateTime existingTime, LocalDateTime fallbackTime) {
        if (!Objects.equals(completedFlag, 1)) {
            return null;
        }
        return existingTime != null ? existingTime : fallbackTime;
    }
}
