package com.freshman.checkin.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
public class DormRoomSaveDTO {

    @NotNull
    private Long buildingId;
    @NotBlank
    private String roomNo;
    private String roomType;
    private Integer capacity;
    private String genderLimit;
    private Integer status;
    private String remark;
}
