package com.freshman.checkin.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
public class MajorSaveDTO {

    @NotNull
    private Long collegeId;
    @NotBlank
    private String majorCode;
    @NotBlank
    private String majorName;
    private String degreeType;
    private Integer schoolYears;
    private String description;
    private Integer status;
    private String remark;
}
