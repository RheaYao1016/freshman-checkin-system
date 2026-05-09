package com.freshman.checkin.vo;

import lombok.Data;

@Data
/**
 * 管理员首页概览统计 VO。包含总人数和各步骤完成人数和比率。
 */
public class AdminOverviewStatisticsVO {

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
