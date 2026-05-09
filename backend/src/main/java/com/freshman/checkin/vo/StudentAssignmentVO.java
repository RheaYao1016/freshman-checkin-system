package com.freshman.checkin.vo;

import lombok.Data;

import java.util.List;

@Data
/**
 * 学生分班/宿舍/辅导员分配信息 VO。跨 college、major、class_info、dorm、counselor 多表。
 */
public class StudentAssignmentVO {

    private Long collegeId;
    private String collegeName;
    private Long majorId;
    private String majorName;
    private Long classId;
    private String className;
    private Long dormRoomId;
    private String buildingName;
    private String roomNo;
    private String campus;
    private List<CounselorSimpleVO> counselorList;
}
