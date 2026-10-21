package com.resboxcommon.exception.handler;


import com.resboxcommon.exception.BusinessException;
import com.resboxcommon.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e){
        return Result.error(e.getMsg());
    }
    @ExceptionHandler(Exception.class)
    public Result<?> handleAllException(Exception e){
        log.error(e.getMessage());
        return Result.error("服务器异常");
    }
}
