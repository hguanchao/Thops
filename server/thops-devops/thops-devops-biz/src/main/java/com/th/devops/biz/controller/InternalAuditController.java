package com.th.devops.biz.controller;

import com.th.common.core.dto.LoginAuditDTO;
import com.th.common.core.http.R;
import com.th.devops.biz.insight.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 服务间审计写入，网关禁止外部访问 /internal/**
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/internal/audit")
public class InternalAuditController {

    private final AuditService auditService;

    @PostMapping("/login")
    public R<String> login(@RequestBody LoginAuditDTO body) {
        Map<String, Object> detail = new HashMap<>();
        detail.put("account", body.getAccount());
        detail.put("success", body.getSuccess());
        auditService.record("login", "auth", body.getUserId(), null, detail, body.getIp());
        return R.success("ok");
    }
}
