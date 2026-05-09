package com.freshman.checkin.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class OperationLogQueryDTO {

    private String operatorName;
    private String operatorRole;
    private String module;
    private String operationType;
    private String result;
    private String keyword;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String sortBy;
    private String sortOrder;
    private Long pageNum = 1L;
    private Long pageSize = 10L;
}
