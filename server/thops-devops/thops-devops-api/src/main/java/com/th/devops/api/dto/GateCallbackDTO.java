package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 构建期门禁回调
 */
@Data
@Schema(description = "门禁回调")
public class GateCallbackDTO {

    @Schema(description = "运行id")
    private Long runId;

    @Schema(description = "阶段标识")
    private String stageKey;

    @Schema(description = "任务标识")
    private String taskKey;

    @Schema(description = "指标名 coverage/branch_coverage/quality_rating/critical_vuln/high_vuln/sast_finding")
    private String metric;

    @Schema(description = "实际值")
    private BigDecimal actual;

    @Schema(description = "阈值")
    private BigDecimal threshold;

    @Schema(description = "比较符 >= <= ==")
    private String operator;

    @Schema(description = "脚本判定结果，平台会重算，不直接信任")
    private Boolean passed;

    @Schema(description = "来源")
    private String source;

    @Schema(description = "报告链接")
    private String reportUrl;

    @Schema(description = "明细")
    private Map<String, Object> detail;
}
