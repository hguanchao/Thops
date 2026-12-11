package com.th.devops.biz.controller;

import com.th.devops.biz.service.IWebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Enumeration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 代码源 Webhook 接收（免登录、按源验签）
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/webhook")
@Tag(name = "Webhook接收", description = "三源代码源事件接收")
public class WebhookController {

    private final IWebhookService webhookService;

    @PostMapping("/{appCode}")
    @Operation(summary = "接收push/MR/Tag事件")
    public ResponseEntity<Void> receive(@PathVariable String appCode,
                                        @RequestBody String body,
                                        HttpServletRequest request) {
        Map<String, String> headers = new HashMap<>();
        Enumeration<String> names = request.getHeaderNames();
        while (names != null && names.hasMoreElements()) {
            String name = names.nextElement();
            headers.put(name.toLowerCase(Locale.ROOT), request.getHeader(name));
        }
        int triggered = webhookService.handle(appCode, headers, body);
        // 未命中触发规则或重复投递都按 204 返回，不产生错误
        return ResponseEntity.status(triggered > 0 ? HttpStatus.OK : HttpStatus.NO_CONTENT).build();
    }
}
