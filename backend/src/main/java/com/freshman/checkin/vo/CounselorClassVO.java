package com.freshman.checkin.vo;

import lombok.Data;

@Data
public class CounselorClassVO {

    private Long classId;
    private String className;
    private String majorName;
    private String collegeName;
    private Integer enrollmentYear;
    private String relationType;
}
