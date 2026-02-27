package org.zyg.api_ratelimiter.utils;

import org.redisson.api.*;
import org.zyg.api_ratelimiter.apiface.RateLimiter;

import java.util.concurrent.TimeUnit;

public class RedisUtils {
    private static final RedissonClient CLIENT = SpringUtil.getBean(RedissonClient.class);

    /**
     * Rate Limit
     * @param key
     * @param rateType
     * @param rate
     * @param rateInterval
     * @return -1    : failure
     *
     */
    public static long rateLimiter(String key, RateType rateType, int rate, int rateInterval) {
        RRateLimiter rateLimiter = CLIENT.getRateLimiter(key);

        if( rateLimiter.isExists()){
            RateLimiterConfig rateLimiterConfig = rateLimiter.getConfig();

            if (TimeUnit.SECONDS.convert(rateLimiterConfig.getRateInterval(), TimeUnit.MILLISECONDS) != rateInterval
                    || rateLimiterConfig.getRate() != rate) {
                rateLimiter.delete();
                rateLimiter.trySetRate(rateType, rate, rateInterval, RateIntervalUnit.SECONDS);

            }
        }
        rateLimiter.trySetRate(rateType, rate, rateInterval, RateIntervalUnit.SECONDS);
        if(rateLimiter.tryAcquire()){
            return rateLimiter.availablePermits();
        }else {
            return -1L;
        }
    }

    /**
     * Get client
     */
    public static RedissonClient getClient() {
        return CLIENT;
    }
}

