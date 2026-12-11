package com.th.devops.biz.controller;

import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.AppRepoBindDTO;
import com.th.devops.api.vo.CommitVO;
import com.th.devops.api.vo.WebhookVO;
import com.th.devops.biz.service.IAppRepoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 应用代码源
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/appRepo")
@Tag(name = "应用代码源", description = "分支、提交与webhook")
public class AppRepoController {

    private final IAppRepoService service;

    @GetMapping("/branches")
    @PreAuthorize("thops:appRepo:branches")
    @Operation(summary = "应用代码源-分支列表")
    public R<List<String>> branches(@RequestParam Long appId) {
        return R.data(service.branches(appId));
    }

    @GetMapping("/commits")
    @PreAuthorize("thops:appRepo:commits")
    @Operation(summary = "应用代码源-最近提交")
    public R<List<CommitVO>> commits(@RequestParam Long appId,
                                     @RequestParam(required = false) String branch) {
        return R.data(service.commits(appId, branch));
    }

    @PostMapping("/bind")
    @PreAuthorize("thops:appRepo:bind")
    @Operation(summary = "应用代码源-绑定")
    public R<String> bind(@RequestBody @Valid AppRepoBindDTO body) {
        boolean isSuccess = service.bind(body);
        return isSuccess ? R.success("绑定成功") : R.fail("绑定失败");
    }

    @PostMapping("/webhook")
    @PreAuthorize("thops:appRepo:webhook")
    @Operation(summary = "应用代码源-生成webhook")
    public R<WebhookVO> webhook(@RequestParam Long appId) {
        return R.data(service.generateWebhook(appId));
    }
}
