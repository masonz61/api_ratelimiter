package org.zyg.api_ratelimiter.apiface;


import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimiter {
    /**
     * Rate Limite key, support Spring EL expression to dynamically obtain method's parameters
     * Format: #code.id #{#code}
     */
    String key() default "";

    /**
     * Rate limit time: unit: second
     */
    int time() default 60;

    /**
     * Rate limit amount
     */
    int count() default 100;

    /**
     * Rate limit type
     */
    LimitType limitType() default LimitType.DEFAULT;

    /**
     * Hint message
     */
    String message() default "Server cannot process any new request. Please try it late.";

    public enum LimitType {
        /**
         * default for global rate limit
         */
        DEFAULT,

        /**
         * Rate limit aims for IP
         */
        IP,

        /**
         * Rate limit for cluster
         */
        CLUSTER
    }

}