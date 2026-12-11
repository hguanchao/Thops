package com.th.devops.biz.controller;

import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.AiAnalyzeDTO;
import com.th.devops.api.dto.AiFeedbackDTO;
import com.th.devops.api.vo.AiAnalysisVO;
import com.th.devops.biz.service.IAiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 归因
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/ai")
@Tag(name = "AI辅助", description = "失败归因API")
public class AiController {

    private final IAiService service;

    @PostMapping("/analyze")
    @PreAuthorize("thops:ai:analyze")
    @Operation(summary = "AI-重新归因")
    public R<AiAnalysisVO> analyze(@RequestBody @Valid AiAnalyzeDTO body) {
        return R.data(service.analyze(body.getRunId(), true));
    }

    @PostMapping("/feedback")
    @PreAuthorize("thops:ai:feedback")
    @Operation(summary = "AI-反馈")
    public R<String> feedback(@RequestBody @Valid AiFeedbackDTO body) {
        boolean isSuccess = service.feedback(body);
        return isSuccess ? R.success("反馈成功") : R.fail("反馈失败");
    }
}
