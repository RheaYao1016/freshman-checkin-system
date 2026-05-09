package com.freshman.checkin.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class MaterialTypeSaveDTO {

    @NotBlank
    private String materialCode;
    @NotBlank
    private String materialName;
    private String submitMode;
    private Integer defaultRequired;
    private Integer needFile;
    private String description;
    private Integer sortOrder;
    private Integer status;
    private String remark;
}
