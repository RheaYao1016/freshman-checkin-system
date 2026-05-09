package com.freshman.checkin.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
public class ClassInfoSaveDTO {

    @NotBlank
    private String classCode;
    @NotBlank
    private String className;
    @NotNull
    private Long collegeId;
    @NotNull
    private Long majorId;
    @NotNull
    private Integer enrollmentYear;
    private Integer status;
    private String remark;
}
