package com.th.devops.biz.insight;

import com.th.common.core.http.R;
import com.th.devops.biz.annotation.AuditLog;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.List;

/**
 * 审计切面：写操作成功后记录动作、对象、变更前后值
 */
@Aspect
@Component
@RequiredArgsConstructor
public class AuditLogAspect {

    private final AuditService auditService;
    private final AuditSnapshotService snapshotService;

    @Around("@annotation(auditLog)")
    public Object around(ProceedingJoinPoint point, AuditLog auditLog) throws Throwable {
        Object targetId = resolveTargetId(point, null);
        Object before = auditLog.snapshot() ? snapshotService.load(auditLog.target(), targetId) : null;
        Object result = point.proceed();
        try {
            Object afterId = auditLog.snapshot() ? resolveTargetId(point, result) : null;
            Object after = auditLog.snapshot() ? snapshotService.load(auditLog.target(), afterId) : null;
            Object recordId = targetId == null ? afterId : targetId;
            auditService.record(auditLog.action(), auditLog.target(), recordId, before,
                    after == null ? point.getArgs() : after);
        } catch (Exception ignored) {
            // 审计自身异常不得影响业务返回值
        }
        return result;
    }

    private Object resolveTargetId(ProceedingJoinPoint point, Object result) {
        MethodSignature signature = (MethodSignature) point.getSignature();
        Method method = signature.getMethod();
        Class<?>[] parameterTypes = method.getParameterTypes();
        Object[] args = point.getArgs();
        for (int i = 0; i < parameterTypes.length; i++) {
            Object arg = args[i];
            if (arg == null) {
                continue;
            }
            if (parameterTypes[i] == Long.class || parameterTypes[i] == long.class) {
                return arg;
            }
            if (parameterTypes[i] == String.class && isNumeric(arg)) {
                return arg;
            }
        }
        for (Object arg : args) {
            Object id = readId(arg);
            if (id != null) {
                return id;
            }
        }
        return readId(result);
    }

    private Object readId(Object value) {
        if (value == null || value instanceof List<?> || value instanceof String) {
            return null;
        }
        if (value instanceof R<?> response) {
            return readId(response.getData());
        }
        if (value instanceof Number) {
            return value;
        }
        try {
            Method getId = value.getClass().getMethod("getId");
            Object id = getId.invoke(value);
            return id instanceof Number || (id instanceof String && isNumeric(id)) ? id : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private boolean isNumeric(Object value) {
        try {
            Long.valueOf(String.valueOf(value));
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
