package com.th.devops.biz.controller;

import com.th.common.core.http.R;
import com.th.devops.biz.approval.ApprovalHandleResult;
import com.th.devops.biz.service.IApprovalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 企微/钉钉审批回调（免登录、验签）
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/approval/callback")
@Tag(name = "审批回调", description = "企微与钉钉审批动作")
public class ApprovalCallbackController {

    private final IApprovalService service;

    @GetMapping("/{channel}")
    @Operation(summary = "IM审批回调GET")
    public R<String> callbackGet(@PathVariable String channel,
                                 @RequestParam Long approvalId,
                                 @RequestParam String action,
                                 @RequestParam String sign,
                                 @RequestParam(required = false) Long userId,
                                 @RequestParam(required = false) String comment) {
        return handle(channel, approvalId, action, sign, userId, comment);
    }

    @PostMapping("/{channel}")
    @Operation(summary = "IM审批回调POST")
    public R<String> callbackPost(@PathVariable String channel,
                                  @RequestParam Long approvalId,
                                  @RequestParam String action,
                                  @RequestParam String sign,
                                  @RequestParam(required = false) Long userId,
                                  @RequestParam(required = false) String comment) {
        return handle(channel, approvalId, action, sign, userId, comment);
    }

    private R<String> handle(String channel, Long approvalId, String action, String sign,
                             Long userId, String comment) {
        ApprovalHandleResult result = service.callback(channel, approvalId, action, sign, userId, comment);
        // 已处理不视为失败，返回明确提示即可
        return R.success(result.message());
    }
}
