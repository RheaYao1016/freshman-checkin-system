package com.freshman.checkin.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

@Data
public class CollegeSaveDTO {

    @NotBlank
    private String collegeCode;
    @NotBlank
    private String collegeName;
    @NotBlank
    @Pattern(regexp = "^\\d{4}$", message = "学院学号段必须为 4 位数字")
    private String studentNoPrefix;
    private String description;
    private Integer status;
    private String remark;
}
