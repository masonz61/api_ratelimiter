package org.zyg.api_ratelimiter.exceptions;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class RateLimiterException extends RuntimeException{
    private final String message;

    public RateLimiterException(String message){
        this.message = message;
    }
}
