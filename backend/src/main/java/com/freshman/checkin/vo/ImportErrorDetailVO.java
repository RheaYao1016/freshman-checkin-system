package com.freshman.checkin.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ImportErrorDetailVO {

    private Long id;
    private Long batchId;
    private Integer rowNo;
    private String rawData;
    private String errorField;
    private String errorMessage;
    private String errorType;
    private String reasonExplanation;
    private String resolutionSuggestion;
    private LocalDateTime createTime;
}
