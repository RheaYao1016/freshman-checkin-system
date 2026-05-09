package com.freshman.checkin.service;

public interface OperationLogHelper {

    void log(String module,
             String operationType,
             String operationDesc,
             Long targetId,
             String targetType,
             Long operatorId,
             String operatorName,
             String operatorRole);
}
