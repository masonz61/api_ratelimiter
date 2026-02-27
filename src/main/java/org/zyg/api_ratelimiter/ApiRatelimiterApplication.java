package org.zyg.api_ratelimiter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@SpringBootApplication
@EnableAspectJAutoProxy
public class ApiRatelimiterApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiRatelimiterApplication.class, args);
    }

}
