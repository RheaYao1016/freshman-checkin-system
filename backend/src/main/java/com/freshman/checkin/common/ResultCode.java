package com.freshman.checkin.common;

import lombok.Getter;

// KEYWORD: ResultCode状态码枚举 SUCCESS(200) FAIL(500) UNAUTHORIZED(401) FORBIDDEN(403) BUSINESS_ERROR(422)
@Getter
public enum ResultCode {

    SUCCESS(200, "success"),
    FAIL(500, "fail"),
    UNAUTHORIZED(401, "unauthorized"),
    FORBIDDEN(403, "forbidden"),
    NOT_FOUND(404, "not found"),
    VALIDATION_ERROR(400, "validation error"),
    BUSINESS_ERROR(422, "business error");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
