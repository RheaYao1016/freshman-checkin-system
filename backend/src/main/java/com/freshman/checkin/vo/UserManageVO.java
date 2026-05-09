package com.freshman.checkin.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserManageVO {

    private Long id;
    private String username;
    private String realName;
    private String role;
    private String phone;
    private String email;
    private Integer status;
    private LocalDateTime lastLoginTime;
    private String remark;
    private LocalDateTime createTime;
    private String admissionNo;
    private String studentNo;
    private String activationState;
    private String currentStep;
    private Boolean canDisable;
    private String disableReason;
}
