package com.pomelo.ai.annotation;

import java.lang.annotation.*;

/**
 * 算法 API 调用的限流注解。
 * 基于 Redis，按用户维度限流。
 *
 * <pre>{@code
 * @RateLimiter(key = "#userId", maxRequests = 10, windowSec = 60)
 * public Result generateCopy(Long userId, ...)
 * }</pre>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimiter {

    /** SpEL 表达式，指定限流 key（如 #userId、#ip） */
    String key() default "";

    /** 时间窗口内最大请求次数 */
    int maxRequests() default 10;

    /** 时间窗口（秒） */
    int windowSec() default 60;

    /** 超出限流时的提示信息 */
    String message() default "请求过于频繁，请稍后再试";
}
