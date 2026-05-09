package com.freshman.checkin.vo;

import lombok.Data;

@Data
public class AbnormalStudentVO {

    private Long studentId;
    private String admissionNo;
    private String studentNo;
    private String name;
    private String className;
    private String currentStep;
    private String abnormalReason;
}
