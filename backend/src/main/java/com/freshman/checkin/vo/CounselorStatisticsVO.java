package com.freshman.checkin.vo;

import lombok.Data;

@Data
public class CounselorStatisticsVO {

    private Long classCount;
    private Long totalStudents;
    private Long infoCompletedCount;
    private Long materialCompletedCount;
    private Long paidCount;
    private Long registeredCount;
    private Long itemsIssuedCount;
    private Long finalCheckedCount;
    private Long abnormalCount;
    private Double finalRate;
}
