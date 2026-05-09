package com.freshman.checkin.exception;

import com.freshman.checkin.common.Result;
import com.freshman.checkin.common.ResultCode;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import javax.validation.ConstraintViolationException;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * 全局异常处理器。将业务异常(BusinessException)和校验异常统一转换
 * 为标准 Result 响应格式返回前端。
 */
// KEYWORD: 全局异常处理 @RestControllerAdvice BusinessException(422) 参数校验(400) 文件大小超限
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理业务异常，返回 code=422 及业务错误信息。
     */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException exception) {
        return Result.failure(exception.getResultCode(), exception.getMessage());
    }

    /**
     * 处理 @RequestBody 参数校验失败，返回 code=400 及字段校验失败详情。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleMethodArgumentNotValidException(MethodArgumentNotValidException exception) {
        // 将所有字段校验错误拼接为分号分隔的字符串
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return Result.failure(ResultCode.VALIDATION_ERROR, message);
    }

    /**
     * 处理 @ModelAttribute / 表单参数绑定校验失败。
     */
    @ExceptionHandler(BindException.class)
    public Result<Void> handleBindException(BindException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return Result.failure(ResultCode.VALIDATION_ERROR, message);
    }

    /**
     * 处理单个参数校验（@Validated + @RequestParam）失败。
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public Result<Void> handleConstraintViolationException(ConstraintViolationException exception) {
        return Result.failure(ResultCode.VALIDATION_ERROR, exception.getMessage());
    }

    /**
     * 处理文件上传超过 max-file-size 配置的异常，返回 413 友好提示。
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException exception) {
        return Result.failure(ResultCode.VALIDATION_ERROR, uploadLimitMessage());
    }

    /**
     * 处理通用文件上传异常，识别底层是否因文件过大触发。
     */
    @ExceptionHandler(MultipartException.class)
    public Result<Void> handleMultipartException(MultipartException exception) {
        if (isUploadLimitException(exception)) {
            return Result.failure(ResultCode.VALIDATION_ERROR, uploadLimitMessage());
        }
        return Result.failure(ResultCode.VALIDATION_ERROR, exception.getMessage());
    }

    /**
     * 兜底异常处理，捕获所有未明确处理的异常。
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception exception) {
        if (isUploadLimitException(exception)) {
            return Result.failure(ResultCode.VALIDATION_ERROR, uploadLimitMessage());
        }
        return Result.failure(ResultCode.FAIL, exception.getMessage());
    }

    /**
     * 递归判断异常链中是否包含上传文件大小超限的异常。
     *
     * @param throwable 异常根
     * @return true 表示因文件过大触发
     */
    private boolean isUploadLimitException(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            String className = current.getClass().getName();
            String message = current.getMessage();
            // 检查是否为 Tomcat 的 FileSizeLimitExceededException 或其子类
            if ("org.apache.tomcat.util.http.fileupload.impl.FileSizeLimitExceededException".equals(className)
                    || className.endsWith("SizeLimitExceededException")) {
                return true;
            }
            // 检查异常消息中是否包含大小超限关键字
            if (message != null) {
                String lower = message.toLowerCase(Locale.ROOT);
                if (lower.contains("maximum upload size exceeded")
                        || lower.contains("filesizelimitexceededexception")
                        || lower.contains("the field file exceeds its maximum permitted size")) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }

    /**
     * 返回上传大小限制的中文提示信息。
     *
     * @return 友好提示字符串
     */
    private String uploadLimitMessage() {
        return "上传文件过大，请上传 20MB 以内的 PDF、JPG 或 PNG 文件。";
    }
}
