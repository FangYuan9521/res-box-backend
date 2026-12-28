package com.resbox.common.exception.handler;


import com.resbox.common.exception.BusinessException;
import com.resbox.api.result.Result;
import jakarta.servlet.http.HttpServletRequest;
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
    public Result<?> handleAllException(Exception e, HttpServletRequest request){
        // 打印完整堆栈，排 500 直接看 logs/resbox.log；返回给前端仍脱敏
        log.error("未处理异常 {} {}", request.getMethod(), request.getRequestURI(), e);
        return Result.error("服务器异常");
    }
}
