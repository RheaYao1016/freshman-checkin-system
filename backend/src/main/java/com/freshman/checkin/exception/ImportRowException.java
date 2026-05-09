package com.freshman.checkin.exception;

import com.freshman.checkin.common.ResultCode;
import lombok.Getter;

@Getter
public class ImportRowException extends BusinessException {

    private final String errorField;

    public ImportRowException(String errorField, String message) {
        super(ResultCode.VALIDATION_ERROR, message);
        this.errorField = errorField;
    }
}
