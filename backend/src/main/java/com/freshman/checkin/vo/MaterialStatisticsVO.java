package com.freshman.checkin.vo;

import lombok.Data;

@Data
public class MaterialStatisticsVO {

    private String materialCode;
    private String materialName;
    private Long approvedCount;
    private Long pendingCount;
    private Long rejectedCount;
}
