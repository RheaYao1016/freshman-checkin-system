package com.freshman.checkin.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class IssuedItemTypeSaveDTO {

    @NotBlank
    private String itemCode;
    @NotBlank
    private String itemName;
    private Integer defaultRequired;
    private Integer needIdentifier;
    private String description;
    private Integer sortOrder;
    private Integer status;
    private String remark;
}
