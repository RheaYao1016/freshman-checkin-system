package com.freshman.checkin.dto;

import lombok.Data;

@Data
public class MajorQueryDTO {

    private String keyword;
    private Integer status;
    private Long collegeId;
    private Long pageNum = 1L;
    private Long pageSize = 10L;
}
