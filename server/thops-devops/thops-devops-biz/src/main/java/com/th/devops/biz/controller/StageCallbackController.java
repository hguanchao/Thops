package com.th.devops.biz.controller;

import com.th.common.core.http.R;
import com.th.common.core.utils.JsonUtil;
import com.th.devops.api.dto.StageCallbackDTO;
import com.th.devops.biz.service.IRunService;
import com.th.devops.biz.util.CallbackVerifier;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Jenkins 阶段回调（免登录、HMAC验签）
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/callback")
@Tag(name = "阶段回调", description = "Jenkins阶段结果回调")
public class StageCallbackController {

    private final CallbackVerifier callbackVerifier;
    private final IRunService runService;

    @PostMapping("/stage")
    @Operation(summary = "阶段结束回调")
    public R<String> stage(@RequestBody String body,
                           @RequestHeader("X-Thops-Timestamp") String timestamp,
                           @RequestHeader("X-Thops-Signature") String signature) {
        callbackVerifier.verify(timestamp, signature, body);
        StageCallbackDTO dto = JsonUtil.toBean(body, StageCallbackDTO.class);
        runService.stageCallback(dto);
        return R.success("已接收");
    }
}
