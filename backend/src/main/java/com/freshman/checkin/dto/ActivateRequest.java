package com.freshman.checkin.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
/**
 * 新生账号激活请求参数。激活时需校验录取编号+姓名+身份证后6位的身份匹配，匹配成功后设置登录账号和密码。
 */
public class ActivateRequest {

    @NotBlank
    private String admissionNo;

    @NotBlank
    private String name;

    @NotBlank
    @Size(min = 6, max = 6)
    private String idCardLast6;

    @NotBlank
    private String username;

    @NotBlank
    @Size(min = 6, max = 50)
    private String password;

    @NotBlank
    private String confirmPassword;
}
