package com.th.common.security.aspect;

import com.th.common.core.constant.IntConst;
import com.th.common.core.exception.AuthException;
import com.th.common.core.http.HttpStatus;
import com.th.common.security.annotation.PreAuthorize;
import com.th.common.security.model.AuthPerm;
import com.th.common.security.model.AuthUser;
import com.th.common.security.utils.AuthUtil;
import com.th.common.security.utils.PermUtil;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.AnnotatedElementUtils;

import java.lang.reflect.Method;
import java.util.List;

/**
 * 接口权限校验切面
 *
 * <p>鉴权只对显式声明生效，不做默认拒绝：方法级注解优先于类级，两级都没有时直接放行。
 * 超级管理员最先短路，避免菜单漏配权限导致管理员被自己的注解拦在门外。
 */
@Aspect
public class PreAuthorizeAspect {

    /**
     * 校验调用方是否持有方法或所在类声明的权限
     *
     * @param point 连接点
     * @return 原方法的返回值
     * @throws Throwable 原方法抛出的异常
     */
    @Around("@annotation(com.th.common.security.annotation.PreAuthorize)"
            + " || @within(com.th.common.security.annotation.PreAuthorize)")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        PreAuthorize annotation = resolve(point);
        if (annotation == null) {
            return point.proceed();
        }
        AuthUser user = AuthUtil.getUser();
        if (user == null) {
            // 命中注解却取不到会话，说明接口落在免登录名单里，按未登录拒绝而不是按无权限拒绝
            throw new AuthException(HttpStatus.UN_AUTHORIZED, "请先登录");
        }
        if (!IntConst.ONE.equals(user.getIsSuper()) && !matches(user.getPermissions(), annotation.value())) {
            throw new AuthException(HttpStatus.FORBIDDEN, "无操作权限");
        }
        return point.proceed();
    }

    /**
     * 解析生效的权限注解
     *
     * <p>切点虽然保证两级注解至少存在一个，但两级都可能存在，必须显式取方法级，
     * 不能靠切点绑定——绑定在两级同时存在时取到的是类级注解。
     *
     * @param point 连接点
     * @return 权限注解，两级都不存在时返回 null
     */
    private PreAuthorize resolve(ProceedingJoinPoint point) {
        MethodSignature signature = (MethodSignature) point.getSignature();
        Class<?> targetClass = point.getTarget().getClass();
        Method method = AopUtils.getMostSpecificMethod(signature.getMethod(), targetClass);
        PreAuthorize onMethod = AnnotatedElementUtils.findMergedAnnotation(method, PreAuthorize.class);
        return onMethod != null ? onMethod : AnnotatedElementUtils.findMergedAnnotation(targetClass, PreAuthorize.class);
    }

    /**
     * 判断持有的权限中是否存在满足所需标识的一项
     *
     * @param permissions 用户持有的权限
     * @param required    所需的权限标识数组
     * @return 是否满足
     */
    private boolean matches(List<AuthPerm> permissions, String[] required) {
        return PermUtil.matches(permissions, required);
    }
}
