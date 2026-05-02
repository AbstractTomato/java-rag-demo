package com.tomato.javaragdemo.common.exception;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * @RestControllerAdvice
 * 表示这是全局异常处理器，专门拦截控制器抛出来的异常
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /*
     * 处理参数校验异常
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Map<String, Object> handleValidException(MethodArgumentNotValidException e){
        Map<String, Object> result = new HashMap<>();
        result.put("code", 400);
        result.put("msg", e.getBindingResult().getFieldError().getDefaultMessage());
        return result;
    }

    /*
    处理通用异常
     */
    @ExceptionHandler(Exception.class)
    public Map<String, Object> handleException(Exception e){
        Map<String, Object> result = new HashMap<>();
        result.put("code", 500);
        result.put("msg", e.getMessage());
        return result;
    }
}
