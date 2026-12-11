package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * DORA 四指标
 */
@Data
@Schema(description = "DORA指标")
public class DoraVO {

    @Schema(description = "部署频率（次/天）")
    private Double deployFrequency;

    @Schema(description = "变更前置时间（小时）")
    private Double leadTimeHours;

    @Schema(description = "变更失败率（0~1）")
    private Double changeFailureRate;

    @Schema(description = "恢复时长（小时）")
    private Double recoveryHours;

    @Schema(description = "趋势")
    private List<DoraPointVO> trend;

    @Schema(description = "恢复时长P50小时")
    private Double recoveryP50Hours;

    @Schema(description = "恢复时长P95小时")
    private Double recoveryP95Hours;

    @Schema(description = "变更前置时间P95小时")
    private Double leadTimeP95Hours;

    @Schema(description = "综合等级 ELITE/HIGH/MEDIUM/LOW")
    private String grade;

    @Schema(description = "按应用对比")
    private List<DoraAppVO> apps;
}
