package com.th.devops.biz.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作审计注解
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AuditLog {

    /**
     * 动作，如 save/deleted/trigger
     *
     * @return 动作
     */
    String action();

    /**
     * 对象，如 app/pipeline/env
     *
     * @return 对象
     */
    String target();

    /**
     * 是否加载实体前后值；目标 id 与返回值不一致时关闭
     *
     * @return 是否加载快照
     */
    boolean snapshot() default true;
}
