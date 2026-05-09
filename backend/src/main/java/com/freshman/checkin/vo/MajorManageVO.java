package com.freshman.checkin.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MajorManageVO {

    private Long id;
    private Long collegeId;
    private String collegeName;
    private String majorCode;
    private String majorName;
    private String degreeType;
    private Integer schoolYears;
    private String description;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
}
