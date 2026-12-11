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
}
