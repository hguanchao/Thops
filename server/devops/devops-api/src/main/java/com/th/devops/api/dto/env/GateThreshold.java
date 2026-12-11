package com.th.devops.api.dto.env;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 发布门禁阈值
 */
@Data
@Schema(description = "发布门禁配置")
public class GateThreshold {

    @Schema(description = "指标，见 GateMetricEnum")
    private Integer metric;

    @Schema(description = "比较符 >= <= ==")
    private String operator;

    @Schema(description = "阈值")
    private BigDecimal threshold;

    @Schema(description = "Prometheus PromQL，为空表示不查指标")
    private String promql;

    @Schema(description = "观察窗口分钟数，0 或缺省表示即时查询")
    private Integer windowMinutes;
}
