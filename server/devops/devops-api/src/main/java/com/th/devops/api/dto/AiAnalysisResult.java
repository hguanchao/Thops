package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * AI 归因结构化输出
 */
@Data
@Schema(description = "AI归因结果")
public class AiAnalysisResult {

    @Schema(description = "根因分类 COMPILE/DEPENDENCY/TEST/QUALITY_GATE/IMAGE/DEPLOY/ENV_CONFIG/RESOURCE/OTHER")
    private String category;

    @Schema(description = "一句话结论")
    private String conclusion;

    @Schema(description = "证据片段")
    private String evidence;

    @Schema(description = "建议动作")
    private String suggestion;

    @Schema(description = "置信度 0~1")
    private BigDecimal confidence;
}
