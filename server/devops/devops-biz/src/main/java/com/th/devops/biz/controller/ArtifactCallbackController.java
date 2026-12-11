package com.th.devops.biz.controller;

import com.th.common.core.http.R;
import com.th.common.core.utils.JsonUtil;
import com.th.devops.api.dto.ArtifactCallbackDTO;
import com.th.devops.biz.service.IArtifactService;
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
 * 制品登记回调（免登录、HMAC验签）
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/callback")
@Tag(name = "制品回调", description = "镜像推送后登记制品")
public class ArtifactCallbackController {

    private final CallbackVerifier callbackVerifier;
    private final IArtifactService artifactService;

    @PostMapping("/artifact")
    @Operation(summary = "登记制品")
    public R<Long> artifact(@RequestBody String body,
                            @RequestHeader("X-Thops-Timestamp") String timestamp,
                            @RequestHeader("X-Thops-Signature") String signature) {
        callbackVerifier.verify(timestamp, signature, body);
        ArtifactCallbackDTO dto = JsonUtil.toBean(body, ArtifactCallbackDTO.class);
        return R.data(artifactService.register(dto));
    }
}
