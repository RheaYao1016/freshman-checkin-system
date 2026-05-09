package com.freshman.checkin.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
/**
 * 学生材料 VO。包含材料类型、提交方式(ONLINE/ONSITE/BOTH)、状态、文件信息和审核历史。
 */
public class StudentMaterialVO {

    private Long studentMaterialId;
    private Long materialTypeId;
    private String materialCode;
    private String materialName;
    private String submitMode;
    private Integer requiredFlag;
    private String materialStatus;
    private LocalDateTime submitTime;
    private LocalDateTime receiveTime;
    private LocalDateTime reviewTime;
    private String reviewComment;
    private Long latestFileId;
    private String fileName;
    private String filePath;
    private String fileReviewStatus;
    private Integer fileAvailable;
    private Integer progressValid;
    private String progressBlockReason;
    private Integer version;
    private List<MaterialReviewHistoryVO> reviewHistory;
}
