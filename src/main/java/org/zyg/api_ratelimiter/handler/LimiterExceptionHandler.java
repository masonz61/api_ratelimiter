package org.zyg.api_ratelimiter.handler;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.zyg.api_ratelimiter.exceptions.RateLimiterException;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Order(1)
@RestControllerAdvice
public class LimiterExceptionHandler {

    @ExceptionHandler({RateLimiterException.class})
    public Map<String, Object> handlerRateLimiterException(RateLimiterException e, HttpServletRequest request){
        log.error("Request address '{}', RateLimit Exception: '{}'", request.getRequestURI(), e.getMessage());
        return result(e.getMessage());
    }

    private Map<String, Object> result(String msg){
        HashMap<String, Object> map = new HashMap<>();
        map.put("code", 500);
        map.put("msg", msg);
        return map;
    }
}
