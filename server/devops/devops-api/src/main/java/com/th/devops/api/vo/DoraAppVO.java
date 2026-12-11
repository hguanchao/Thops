package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * DORA 按应用对比
 */
@Data
@Schema(description = "DORA应用对比")
public class DoraAppVO {

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "应用名称")
    private String appName;

    @Schema(description = "部署频率（次/天）")
    private Double deployFrequency;

    @Schema(description = "变更前置时间（小时）")
    private Double leadTimeHours;

    @Schema(description = "变更失败率（0~1）")
    private Double changeFailureRate;

    @Schema(description = "恢复时长（小时）")
    private Double recoveryHours;
}
