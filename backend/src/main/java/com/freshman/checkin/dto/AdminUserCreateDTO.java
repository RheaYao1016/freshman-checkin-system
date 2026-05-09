package com.freshman.checkin.dto;

import lombok.Data;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
public class AdminUserCreateDTO {

    @NotBlank
    @Size(max = 50)
    private String username;

    @NotBlank
    @Size(max = 50)
    private String realName;

    @NotBlank
    @Pattern(regexp = "ADMIN|COUNSELOR", message = "role must be ADMIN or COUNSELOR")
    private String role;

    @Size(max = 20)
    private String phone;

    @Email
    @Size(max = 100)
    private String email;

    private Integer status;

    @Size(max = 255)
    private String remark;
}
