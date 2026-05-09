package com.freshman.checkin.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
/**
 * 学生个人资料 VO。包含基础信息(姓名/性别等只读)和补充信息(联系方式/地址等)。身份证号已脱敏。
 */
public class StudentProfileVO {

    private Long id;
    private String username;
    private String admissionNo;
    private String studentNo;
    private String name;
    private String gender;
    private String idCard;
    private LocalDate birthDate;
    private Integer enrollmentYear;
    private String admissionType;
    private String studentStatus;
    private String phone;
    private String email;
    private String nation;
    private String politicalStatus;
    private String nativePlace;
    private String householdAddress;
    private String currentAddress;
    private String familyAddress;
    private String emergencyContactName;
    private String emergencyContactRelation;
    private String emergencyContactPhone;
    private LocalDateTime arrivalTime;
    private String arrivalStation;
    private String transportType;
    private Integer needPickup;
    private String healthNote;
    private Integer fillStatus;
    private LocalDateTime submitTime;
    private String remark;
}
