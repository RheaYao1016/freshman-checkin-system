package com.freshman.checkin.dto;

import lombok.Data;

@Data
public class ClassInfoQueryDTO {

    private String keyword;
    private Integer status;
    private Long collegeId;
    private Long majorId;
    private Integer enrollmentYear;
    private Long pageNum = 1L;
    private Long pageSize = 10L;
}
