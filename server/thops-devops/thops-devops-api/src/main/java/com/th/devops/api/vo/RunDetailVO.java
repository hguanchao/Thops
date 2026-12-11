package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 运行详情
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "运行详情")
public class RunDetailVO extends RunVO {

    @Schema(description = "阶段列表")
    private List<RunStageVO> stages;

    @Schema(description = "关联制品")
    private ArtifactVO artifact;

    @Schema(description = "AI归因")
    private AiAnalysisVO aiAnalysis;

    @Schema(description = "构建期门禁结果")
    private List<GateResultVO> gates;

    @Schema(description = "预检审查")
    private PrecheckReviewVO precheck;
}
