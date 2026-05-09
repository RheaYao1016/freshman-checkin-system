package com.freshman.checkin.service.impl;

import com.freshman.checkin.entity.OperationLog;
import com.freshman.checkin.service.OperationLogHelper;
import com.freshman.checkin.service.OperationLogService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
/**
 * 操作日志写入服务。在业务关键操作处调用，记录操作人、操作类型、目标对象等信息到 operation_log 表，用于审计追溯。
 */
public class OperationLogHelperImpl implements OperationLogHelper {

    private final OperationLogService operationLogService;

    public OperationLogHelperImpl(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @Override
    public void log(String module,
                    String operationType,
                    String operationDesc,
                    Long targetId,
                    String targetType,
                    Long operatorId,
                    String operatorName,
                    String operatorRole) {
        OperationLog log = new OperationLog();
        log.setModule(module);
        log.setOperationType(operationType);
        log.setOperationDesc(operationDesc);
        log.setTargetId(targetId);
        log.setTargetType(targetType);
        log.setOperatorId(operatorId);
        log.setOperatorName(operatorName);
        log.setOperatorRole(operatorRole);
        log.setResult("SUCCESS");
        log.setOperationTime(LocalDateTime.now());
        operationLogService.save(log);
    }
}
