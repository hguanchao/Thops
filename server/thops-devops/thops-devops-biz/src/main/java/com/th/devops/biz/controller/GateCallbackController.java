package com.th.devops.biz.controller;

import com.th.common.core.http.R;
import com.th.common.core.utils.JsonUtil;
import com.th.devops.api.dto.GateCallbackDTO;
import com.th.devops.biz.service.IGateService;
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
 * 构建期门禁回调（免登录、HMAC验签）
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/callback")
@Tag(name = "门禁回调", description = "Jenkins门禁结果回调")
public class GateCallbackController {

    private final CallbackVerifier callbackVerifier;
    private final IGateService gateService;
    private final IRunService runService;

    @PostMapping("/gate")
    @Operation(summary = "门禁结果回调")
    public R<String> gate(@RequestBody String body,
                          @RequestHeader("X-Thops-Timestamp") String timestamp,
                          @RequestHeader("X-Thops-Signature") String signature) {
        callbackVerifier.verify(timestamp, signature, body);
        GateCallbackDTO dto = JsonUtil.toBean(body, GateCallbackDTO.class);
        boolean passed = gateService.evaluateStage(dto);
        if (!passed) {
            runService.gateFailed(dto.getRunId(), dto.getStageKey(), dto.getTaskKey(),
                    "门禁指标未达标：" + dto.getMetric());
        }
        return passed ? R.success("门禁通过") : R.fail("门禁未通过");
    }
}
