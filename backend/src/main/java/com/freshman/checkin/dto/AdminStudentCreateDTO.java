package com.freshman.checkin.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
/**
 * 管理员创建/导入学生的数据传输对象。包含学生基础信息、补充信息，用于 CSV 导入和手工创建。
 */
public class AdminStudentCreateDTO {

    private String username;
    @NotBlank
    private String admissionNo;
    private String studentNo;
    @NotBlank
    private String name;
    private String gender;
    @NotBlank
    private String idCard;
    private LocalDate birthDate;
    @NotNull
    private Integer enrollmentYear;
    @NotNull
    private Long collegeId;
    @NotNull
    private Long majorId;
    @NotNull
    private Long classId;
    private Long dormBuildingId;
    private Long dormRoomId;
    private String admissionType;
    private String studentStatus;
    private Integer status;
    private String remark;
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
}
