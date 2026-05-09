package com.freshman.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("checkin_status")
// KEYWORD: CheckinStatus 6步报到流程 infoCompleted/materialCompleted/paid/registered/itemsIssued/finalChecked
/**
 * 报到状态表(checkin_status)映射实体。追踪每位新生的完整报到流程(6个步骤)进度。version 字段用于乐观锁防并发。
 */
public class CheckinStatus {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private Integer infoCompleted;
    private LocalDateTime infoCompletedTime;
    private Integer materialCompleted;
    private LocalDateTime materialCompletedTime;
    private Long materialOperatorId;
    private Integer paymentSubmitted;
    private LocalDateTime paymentSubmittedTime;
    private Long paymentProofFileId;
    private String paymentProofNote;
    private Integer paid;
    private LocalDateTime paidTime;
    private Long paidOperatorId;
    private Integer registered;
    private LocalDateTime registeredTime;
    private Long registeredOperatorId;
    private Integer itemsIssued;
    private LocalDateTime itemsIssuedTime;
    private Long itemsOperatorId;
    private Integer finalChecked;
    private LocalDateTime finalCheckedTime;
    private Long finalOperatorId;
    // KEYWORD: currentStep 当前流程步骤 abnormalFlag 异常标记 流程控制
    private String currentStep;
    private Integer abnormalFlag;
    private String abnormalReason;
    private String remark;
    @Version
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
