package com.freshman.checkin.dto;

import lombok.Data;

@Data
/**
 * 管理员学生列表查询参数。包含关键字搜索、多条件筛选(学院/专业/班级/年级/学籍状态)、报到流程各步骤过滤、排序字段和分页参数。
 */
public class AdminStudentQueryDTO {

    private String keyword;
    private Long collegeId;
    private Long majorId;
    private Long classId;
    private Integer enrollmentYear;
    private Integer infoCompleted;
    private Integer materialCompleted;
    private Integer paid;
    private Integer registered;
    private Integer itemsIssued;
    private Integer finalChecked;
    private Integer abnormalFlag;
    private String studentStatus;
    private String sortBy;
    private String sortOrder;
    private String detailSortBy;
    private String detailSortOrder;
    private Long pageNum = 1L;
    private Long pageSize = 10L;
}
