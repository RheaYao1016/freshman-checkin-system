package com.freshman.checkin.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ImportBatchResultVO {

    private Long batchId;
    private String batchNo;
    private String status;
    private Integer totalCount;
    private Integer successCount;
    private Integer failCount;
}
