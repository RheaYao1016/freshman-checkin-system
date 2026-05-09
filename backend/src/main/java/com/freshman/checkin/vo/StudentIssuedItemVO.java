package com.freshman.checkin.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
/**
 * 学生发放事项 VO。recommendedIdentifier 为系统推荐的编号(如宿舍钥匙=房间号)。
 */
public class StudentIssuedItemVO {

    private Long issueRecordId;
    private Long itemTypeId;
    private String itemCode;
    private String itemName;
    private Integer defaultRequired;
    private Integer needIdentifier;
    private String itemIdentifier;
    private String issueStatus;
    private LocalDateTime issueTime;
    private Long issuerId;
    private LocalDateTime receiveConfirmTime;
    private String remark;
    private Integer version;
    private String recommendedIdentifier;
}
