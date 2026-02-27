package org.zyg.api_ratelimiter.aop;

import jakarta.servlet.http.HttpServletRequest;
import jodd.util.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.redisson.api.RateType;
import org.springframework.context.expression.BeanFactoryResolver;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.core.annotation.Order;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.ParserContext;
import org.springframework.expression.common.TemplateParserContext;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.zyg.api_ratelimiter.apiface.RateLimiter;
import org.zyg.api_ratelimiter.utils.RedisUtils;
import org.zyg.api_ratelimiter.utils.ServletUtil;
import org.zyg.api_ratelimiter.utils.SpringUtil;
import reactor.netty.http.server.HttpServerRequest;

import java.lang.reflect.Method;

@Slf4j
@Aspect
@Order(1)
public class RateLimiterAspect {
    private static final String LIMITER_KEY  = "global:limiter";

    /**
     * Define Spring EL parser
     */
    private final ExpressionParser parser =new SpelExpressionParser();

    /**
     * Define SpEL parser conext
     */
    private final ParserContext parserContext = new TemplateParserContext();

    /**
     * Method parser
     */
    private final ParameterNameDiscoverer pnd = new DefaultParameterNameDiscoverer();

    /**
     *  \@within(rateLimiter) and @annotation(rateLimiter)
     */
    @Before("@within(rateLimiter) || @annotation(rateLimiter)")
    public void doBefore(JoinPoint point, RateLimiter rateLimiter) {
        if( rateLimiter == null) {
            // no passing RateLimiter, get one from class
            Class<?> targetClass = point.getTarget().getClass();
            rateLimiter = targetClass.getAnnotation(RateLimiter.class);
            if( rateLimiter == null) {
                return;
            }
        }
        int time = rateLimiter.time();
        int count = rateLimiter.count();
        try {
            String combineKey = getCombineKey(rateLimiter, point);
            RateType rateType = RateType.OVERALL;
            if( rateLimiter.limitType() == RateLimiter.LimitType.CLUSTER) {
                rateType= RateType.PER_CLIENT;
            }
            long number = RedisUtils.rateLimiter(combineKey, rateType, count, time);
            if( number == -1) {
                throw new RateLimiterException(rateLimiter.message());
            }
            log.debug("Limit tokens =>{}, Remaining tokens => {}, Cache key => {}", count, number, combineKey);
        }catch (Exception e){
            if( e instanceof RateLimiterException){
                throw e;
            }else {
                throw new RuntimeException("Server rate limit exception. Please try later", e);
            }
        }
    }

    private String getCombineKey(RateLimiter rateLimiter, JoinPoint point){
        String key = rateLimiter.key();

        if(StringUtils.hasText(key) && key.contains("#")){
            MethodSignature signature = (MethodSignature) point.getSignature();
            Method targetMethod = signature.getMethod();
            Object[] args = point.getArgs();
            MethodBasedEvaluationContext context = new MethodBasedEvaluationContext(null, targetMethod, args, pnd);
            context.setBeanResolver(new BeanFactoryResolver(SpringUtil.getBeanFactory()));
            Expression expression;
            if(key.startsWith(parserContext.getExpressionPrefix()) && key.endsWith(parserContext.getExpressionSuffix())){
                expression = parser.parseExpression(key, parserContext);
            }else{
                expression = parser.parseExpression(key);
            }
            key = expression.getValue(context, String.class);

        }
        StringBuilder str = new StringBuilder(LIMITER_KEY);
        HttpServletRequest request = getRequest();
        str.append(request.getRequestURI()).append(":");
        if(rateLimiter.limitType() == RateLimiter.LimitType.IP) {
            str.append(ServletUtil.getClientIP(request)).append(":");
        }else if(rateLimiter.limitType() == RateLimiter.LimitType.CLUSTER) {
            str.append(RedisUtils.getClient().getId()).append(":");
        }
        return str.append(key).toString();
    }

    private HttpServletRequest getRequest() {
        try{
            ServletRequestAttributes attributes =(ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            return attributes.getRequest();
        }catch (Exception e){
            return null;
        }
    }
}
