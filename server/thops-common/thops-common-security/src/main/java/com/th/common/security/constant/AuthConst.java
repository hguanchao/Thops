package com.th.common.security.constant;

import com.th.common.core.utils.CollUtil;

import java.util.Set;

/**
 * 认证常量
 */
public interface AuthConst {

    /**
     * 客户端id
     */
    String CLIENT_ID = "Client-Id";

    /**
     * 客户端Token
     */
    String CLIENT_TOKEN = "Client-Token";


    /**
     * 默认鉴权排除的请求路径
     *
     * <p>`/internal/**` 只允许服务间调用：网关注入 InternalPathFilter 统一拦截该前缀，
     * 服务间没有用户会话，不能按令牌鉴权，租户由入参显式传入。
     */
    Set<String> DEFAULT_EXCLUDE_PATH = CollUtil.asSet(
            "/login",
            "/**/captcha",
            "/api/jenkins/**",
            "/internal/**",
            "/tenant/list",
            "/actuator/health",
            "/v3/api-docs/**",
            "/error/**"
    );
}
