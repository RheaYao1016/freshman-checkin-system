package com.freshman.checkin.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DormRoomManageVO {

    private Long id;
    private Long buildingId;
    private String buildingName;
    private String campus;
    private String roomNo;
    private String roomType;
    private Integer capacity;
    private String genderLimit;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
}
