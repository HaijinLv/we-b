package com.haijin.graphics.graphicsapiserver.handler;

import com.haijin.graphics.graphicsapiserver.common.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.OK)
    public Result<?> handleMessageNotReadable(HttpMessageNotReadableException e) {
        log.error("请求体解析失败", e);
        return Result.error(400, "请求数据格式错误: " + e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.OK)
    public Result<?> handleAll(Exception e) {
        log.error("未捕获异常", e);
        Throwable cause = e;
        while (cause.getCause() != null) cause = cause.getCause();
        String detail = cause.getMessage() != null ? cause.getMessage() : cause.getClass().getSimpleName();
        return Result.error(500, "服务器异常: " + detail);
    }
}
