package com.th.system.api.feign;

import com.th.common.core.constant.SysConst;
import com.th.common.security.model.AuthUser;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 系统服务契约
 *
 * <p>只暴露服务间调用：网关会拦截 /internal 前缀，这类接口不对外。
 * 内部接口没有用户会话，租户一律通过查询条件显式传入。
 */
@FeignClient(name = SysConst.APPLICATION_SYSTEM_NAME, path = "/internal")
public interface ISystemFeign {

    /**
     * 获取认证用户信息
     *
     * @param tenantId 租户id
     * @param account  用户账号
     * @return 认证用户信息
     */
    @GetMapping(value = "/user/auth")
    AuthUser userAuth(@RequestParam("tenantId") String tenantId, @RequestParam("account") String account);
}
