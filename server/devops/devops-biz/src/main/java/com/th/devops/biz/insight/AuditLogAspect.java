package com.th.devops.biz.insight;

import com.th.devops.biz.annotation.AuditLog;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

/**
 * 审计切面：写操作成功后记录动作与入参
 *
 * <p>需要变更前后值的场景（环境变量、部署目标、环境策略）由 Service 显式补充 before/after，
 * 切面只负责覆盖其余增删改操作的「谁在何时做了什么」。
 */
@Aspect
@Component
@RequiredArgsConstructor
public class AuditLogAspect {

    private final AuditService auditService;

    @Around("@annotation(auditLog)")
    public Object around(ProceedingJoinPoint point, AuditLog auditLog) throws Throwable {
        Object result = point.proceed();
        try {
            Object targetId = resolveTargetId(point);
            auditService.record(auditLog.action(), auditLog.target(), targetId, null, point.getArgs());
        } catch (Exception ignored) {
            // 审计自身异常不得影响业务返回值
        }
        return result;
    }

    private Object resolveTargetId(ProceedingJoinPoint point) {
        MethodSignature signature = (MethodSignature) point.getSignature();
        Method method = signature.getMethod();
        Class<?>[] parameterTypes = method.getParameterTypes();
        Object[] args = point.getArgs();
        for (int i = 0; i < parameterTypes.length; i++) {
            if (args[i] == null) {
                continue;
            }
            if (parameterTypes[i] == Long.class || parameterTypes[i] == long.class) {
                return args[i];
            }
        }
        return null;
    }
}
