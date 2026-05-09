package com.freshman.checkin.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
/**
 * 登录请求参数。支持用户名(username)、学号(studentNo)、录取编号(admissionNo)三种方式登录。
 */
public class LoginRequest {

    @NotBlank(message = "username must not be blank")
    private String username;

    @NotBlank(message = "password must not be blank")
    private String password;
}
