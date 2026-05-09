package com.freshman.checkin.dto;

import lombok.Data;

@Data
public class ImportBatchQueryDTO {

    private String keyword;
    private String status;
    private String sortBy;
    private String sortOrder;
    private Long pageNum = 1L;
    private Long pageSize = 10L;
}
