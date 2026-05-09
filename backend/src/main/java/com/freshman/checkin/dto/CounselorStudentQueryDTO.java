package com.freshman.checkin.dto;

import lombok.Data;

@Data
/**
 * 辅导员端学生列表查询参数。与 AdminStudentQueryDTO 类似但不含学院/专业筛选(辅导员只能看本班)。
 */
public class CounselorStudentQueryDTO {

    private String keyword;
    private Long classId;
    private Integer materialCompleted;
    private Integer paid;
    private Integer registered;
    private Integer itemsIssued;
    private Integer finalChecked;
    private Integer abnormalFlag;
    private String studentStatus;
    private String sortBy;
    private String sortOrder;
    private Long pageNum = 1L;
    private Long pageSize = 10L;
}
