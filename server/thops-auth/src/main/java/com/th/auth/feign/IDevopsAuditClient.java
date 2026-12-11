package com.th.auth.feign;

import com.th.common.core.dto.LoginAuditDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 登录审计写入
 */
@FeignClient(name = "thops-devops", path = "/internal/audit")
public interface IDevopsAuditClient {

    /**
     * 记录登录结果
     *
     * @param body 审计内容
     */
    @PostMapping("/login")
    void login(@RequestBody LoginAuditDTO body);
}
