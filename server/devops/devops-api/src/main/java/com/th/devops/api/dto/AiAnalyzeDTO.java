package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * AI 归因请求
 */
@Data
@Schema(description = "AI归因")
public class AiAnalyzeDTO {

    @Schema(description = "运行id")
    @NotNull(message = "运行不能为空")
    private Long runId;
}
