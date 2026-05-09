package com.freshman.checkin.dto;

import lombok.Data;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class AdminUserUpdateDTO {

    @NotBlank
    @Size(max = 50)
    private String username;

    @NotBlank
    @Size(max = 50)
    private String realName;

    @Size(max = 20)
    private String phone;

    @Email
    @Size(max = 100)
    private String email;

    private Integer status;

    @Size(max = 255)
    private String remark;
}
