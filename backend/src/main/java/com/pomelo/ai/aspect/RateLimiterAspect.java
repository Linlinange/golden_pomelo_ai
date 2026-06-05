package com.pomelo.ai.aspect;

import com.pomelo.ai.annotation.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 限流切面。
 *
 * Redis 可用时使用 Redis + Lua 实现分布式限流；
 * Redis 不可用时降级为本地 ConcurrentHashMap 单机限流（仅适用于 demo/单实例）。
 */
@Slf4j
@Aspect
@Component
public class RateLimiterAspect {

    private final ParameterNameDiscoverer paramNameDiscoverer = new DefaultParameterNameDiscoverer();
    private final ExpressionParser parser = new SpelExpressionParser();

    /** 降级本地限流存储（key → {windowStart, count}） */
    private final Map<String, LocalCounter> localStore = new ConcurrentHashMap<>();

    /** Redis 模板（Redis 不可用时为 null，降级本地限流） */
    private final org.springframework.data.redis.core.RedisTemplate<String, Object> redisTemplate;

    public RateLimiterAspect(
            @org.springframework.beans.factory.annotation.Autowired(required = false)
            org.springframework.data.redis.core.RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Around("@annotation(rateLimiter)")
    public Object around(ProceedingJoinPoint joinPoint, RateLimiter rateLimiter) throws Throwable {
        String key = resolveKey(joinPoint, rateLimiter);
        int maxRequests = rateLimiter.maxRequests();
        int windowSec = rateLimiter.windowSec();

        if (redisTemplate != null) {
            // Redis 分布式限流
            if (!tryAcquireRedis(key, maxRequests, windowSec)) {
                log.warn("[限流] 触发 Redis 限流: key={}, max={}/{}s", key, maxRequests, windowSec);
                throw new RuntimeException(rateLimiter.message());
            }
        } else {
            // 降级本地限流
            if (!tryAcquireLocal(key, maxRequests, windowSec)) {
                log.warn("[限流] 触发本地限流: key={}, max={}/{}s", key, maxRequests, windowSec);
                throw new RuntimeException(rateLimiter.message());
            }
        }

        return joinPoint.proceed();
    }

    /** Redis 滑动窗口限流（使用 INCR + EXPIRE） */
    private boolean tryAcquireRedis(String key, int maxRequests, int windowSec) {
        try {
            String redisKey = "ratelimit:" + key;
            Long count = redisTemplate.opsForValue().increment(redisKey);
            if (count != null && count == 1) {
                redisTemplate.expire(redisKey, java.time.Duration.ofSeconds(windowSec));
            }
            return count != null && count <= maxRequests;
        } catch (Exception e) {
            log.warn("[限流] Redis 操作失败，放行: {}", e.getMessage());
            return true;
        }
    }

    /** 本地固定窗口限流 */
    private synchronized boolean tryAcquireLocal(String key, int maxRequests, int windowSec) {
        long now = System.currentTimeMillis();
        LocalCounter counter = localStore.get(key);

        if (counter == null || (now - counter.windowStart) > windowSec * 1000L) {
            localStore.put(key, new LocalCounter(now, 1));
            return true;
        }

        if (counter.count >= maxRequests) {
            return false;
        }

        counter.count++;
        return true;
    }

    /** 解析 SpEL key */
    private String resolveKey(ProceedingJoinPoint joinPoint, RateLimiter rateLimiter) {
        String keyExpr = rateLimiter.key();
        if (keyExpr.isEmpty()) {
            // 默认用请求 IP
            HttpServletRequest request = ((ServletRequestAttributes)
                    RequestContextHolder.getRequestAttributes()).getRequest();
            return getClientIp(request);
        }

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        Object[] args = joinPoint.getArgs();
        String[] paramNames = paramNameDiscoverer.getParameterNames(method);

        if (paramNames == null) {
            return keyExpr;
        }

        StandardEvaluationContext ctx = new StandardEvaluationContext();
        for (int i = 0; i < paramNames.length; i++) {
            ctx.setVariable(paramNames[i], args[i]);
        }

        Expression expression = parser.parseExpression(keyExpr);
        return String.valueOf(expression.getValue(ctx));
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip != null ? ip : "unknown";
    }

    private static class LocalCounter {
        final long windowStart;
        int count;

        LocalCounter(long windowStart, int count) {
            this.windowStart = windowStart;
            this.count = count;
        }
    }
}
