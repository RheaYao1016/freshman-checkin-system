package com.freshman.checkin.vo;

import lombok.Data;

@Data
public class IssuedItemStatisticsVO {

    private String itemCode;
    private String itemName;
    private Long issuedCount;
    private Long pendingCount;
}
