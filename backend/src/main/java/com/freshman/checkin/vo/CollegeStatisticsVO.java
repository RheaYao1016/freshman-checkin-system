package com.freshman.checkin.vo;

import lombok.Data;

@Data
/**
 * 学院报到率统计 VO。按学院统计报到人数和比率。
 */
public class CollegeStatisticsVO {

    private Long collegeId;
    private String collegeName;
    private Long totalStudents;
    private Long finalCheckedCount;
    private Double finalRate;
}
