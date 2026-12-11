package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

/**
 * DORA 趋势点
 */
@Data
@Schema(description = "DORA趋势点")
public class DoraPointVO {

    @Schema(description = "日期")
    private LocalDate date;

    @Schema(description = "部署频率")
    private Double deployFrequency;

    @Schema(description = "前置时间（小时）")
    private Double leadTimeHours;

    @Schema(description = "变更失败率")
    private Double changeFailureRate;

    @Schema(description = "恢复时长（小时）")
    private Double recoveryHours;
}
