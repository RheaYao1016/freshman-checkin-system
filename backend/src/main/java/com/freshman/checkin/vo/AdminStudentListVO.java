package com.freshman.checkin.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
/**
 * 管理员/辅导员学生列表展示 VO。聚合 student、college、major、class_info、dorm、student_detail、checkin_status 多表数据。
 */
public class AdminStudentListVO {

    private Long studentId;
    private String admissionNo;
    private String studentNo;
    private String name;
    private String gender;
    private String studentStatus;
    private String collegeName;
    private String majorName;
    private String className;
    private String dormInfo;
    private String phone;
    private LocalDateTime arrivalTime;
    private Integer status;
    private Integer infoCompleted;
    private Integer materialCompleted;
    private Integer paymentSubmitted;
    private LocalDateTime paymentSubmittedTime;
    private Long paymentProofFileId;
    private Integer paid;
    private Integer registered;
    private Integer itemsIssued;
    private Integer finalChecked;
    private String currentStep;
    private Integer abnormalFlag;
    private String abnormalReason;
}
