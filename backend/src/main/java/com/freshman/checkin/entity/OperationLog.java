package com.freshman.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("operation_log")
/**
 * 操作日志表(operation_log)映射实体。记录三端用户的关键操作，用于审计和追溯。
 */
public class OperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long operatorId;
    private String operatorName;
    private String operatorRole;
    private String module;
    private String operationType;
    private String operationDesc;
    private Long targetId;
    private String targetType;
    private String requestMethod;
    private String requestUri;
    private String ipAddress;
    private LocalDateTime operationTime;
    private String result;
    private String errorMessage;
    private LocalDateTime createTime;
}
