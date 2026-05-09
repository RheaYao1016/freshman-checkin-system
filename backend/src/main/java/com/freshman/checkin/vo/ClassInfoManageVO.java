package com.freshman.checkin.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ClassInfoManageVO {

    private Long id;
    private String classCode;
    private String className;
    private Long collegeId;
    private String collegeName;
    private Long majorId;
    private String majorName;
    private Integer enrollmentYear;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
}
