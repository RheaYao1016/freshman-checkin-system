package com.freshman.checkin.dto;

import lombok.Data;

@Data
public class BaseDataQueryDTO {

    private String keyword;
    private Integer status;
    private Long pageNum = 1L;
    private Long pageSize = 10L;
}
