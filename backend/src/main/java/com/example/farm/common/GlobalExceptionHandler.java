package com.example.farm.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/**
 * 全局异常处理：业务异常、参数校验异常和未捕获异常统一转换为 Result。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 业务异常：记录 WARN 日志，按异常携带的业务码返回统一结构。 */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e) {
        log.warn("业务异常：code={}, msg={}", e.getCode(), e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }

    /** 参数校验异常：取第一个字段错误提示，按 400 返回。 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidationException(MethodArgumentNotValidException e) {
        FieldError fieldError = e.getBindingResult().getFieldError();
        String msg = fieldError != null ? fieldError.getDefaultMessage() : "参数校验失败";
        log.warn("参数校验失败：{}", msg);
        return Result.error(ResultCode.BAD_REQUEST.getCode(), msg);
    }

    /**
     * 请求体不是合法 JSON、参数类型不匹配、缺少必填参数等：统一按 400 返回，
     * 避免前端把请求格式错误误判成系统故障（500）。
     */
    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            BindException.class
    })
    public Result<Void> handleBadRequest(Exception e) {
        log.warn("请求参数错误：{}", e.getMessage());
        return Result.error(ResultCode.BAD_REQUEST.getCode(), "请求参数或请求体格式不正确");
    }

    /**
     * 上传文件超过 spring.servlet.multipart.max-file-size 时，Spring 会在进入 Controller 前抛异常；
     * 按任务指定返回统一错误提示。
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleMaxUploadSize(MaxUploadSizeExceededException e) {
        log.warn("上传文件超过限制：{}", e.getMessage());
        return Result.error(ResultCode.BAD_REQUEST.getCode(), "文件大小超过限制（最大5MB）");
    }

    /**
     * 上传接口没有携带 file 参数时，返回 400 + 明确提示。
     */
    @ExceptionHandler(MissingServletRequestPartException.class)
    public Result<Void> handleMissingServletRequestPart(MissingServletRequestPartException e) {
        log.warn("上传请求缺少文件参数：{}", e.getMessage());
        return Result.error(ResultCode.BAD_REQUEST.getCode(), "请选择要上传的文件");
    }

    /**
     * 请求方法不对（例如对 PUT 接口发了 POST）：返回 400，而不是落到 500。
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<Void> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        log.warn("请求方法不支持：{}", e.getMessage());
        return Result.error(ResultCode.BAD_REQUEST.getCode(), "请求方法不支持，请检查 GET/POST/PUT/DELETE");
    }

    /** 兜底异常：记录完整堆栈，只向前端返回通用提示，避免泄露内部信息。 */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleGenericException(Exception e) {
        log.error("系统异常：", e);
        return Result.error(ResultCode.ERROR);
    }
}
