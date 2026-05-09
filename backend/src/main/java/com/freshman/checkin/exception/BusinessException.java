package com.freshman.checkin.exception;

import com.freshman.checkin.common.ResultCode;
import lombok.Getter;

/**
 * 业务异常，携带 ResultCode 枚举。在 Service 层抛出，由 GlobalExceptionHandler 统一捕获并返回。
 */
@Getter
public class BusinessException extends RuntimeException {

    /** 业务状态码 */
    private final ResultCode resultCode;

    /**
     * 构造业务异常。
     *
     * @param resultCode 状态码枚举
     * @param message    业务错误描述
     */
    public BusinessException(ResultCode resultCode, String message) {
        super(message);
        this.resultCode = resultCode;
    }
}
