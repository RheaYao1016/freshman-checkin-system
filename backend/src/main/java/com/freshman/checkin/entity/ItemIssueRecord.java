package com.freshman.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("item_issue_record")
/**
 * 发放事项记录表(item_issue_record)映射实体。记录每位学生的发放事项状态，version 用于并发控制。
 */
public class ItemIssueRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private Long itemTypeId;
    private String itemIdentifier;
    private String issueStatus;
    private LocalDateTime issueTime;
    private Long issuerId;
    private LocalDateTime receiveConfirmTime;
    @Version
    private Integer version;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
