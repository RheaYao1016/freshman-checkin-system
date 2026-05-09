package com.freshman.checkin.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
/**
 * 报到进度 VO。包含6个步骤的完成状态和时间戳、进度百分比、异常标记。version 用于乐观锁。
 */
public class StudentCheckinVO {

    private Integer infoCompleted;
    private LocalDateTime infoCompletedTime;
    private Integer materialCompleted;
    private LocalDateTime materialCompletedTime;
    private Integer paymentSubmitted;
    private LocalDateTime paymentSubmittedTime;
    private Long paymentProofFileId;
    private String paymentProofFileName;
    private String paymentProofNote;
    private Integer paid;
    private LocalDateTime paidTime;
    private Integer registered;
    private LocalDateTime registeredTime;
    private Integer itemsIssued;
    private LocalDateTime itemsIssuedTime;
    private Integer finalChecked;
    private LocalDateTime finalCheckedTime;
    private String currentStep;
    private Integer abnormalFlag;
    private String abnormalReason;
    private Integer version;
    private Integer progressPercent;
}
