package com.th.devops.api.dto.env;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 发布门禁阈值
 */
@Data
@Schema(description = "发布门禁配置")
public class GateThreshold {

    @NotNull(message = "门禁指标不能为空")
    @Schema(description = "指标，见 GateMetricEnum")
    private Integer metric;

    @NotBlank(message = "比较符不能为空")
    @Pattern(regexp = ">=|<=|==", message = "比较符只能是 >= <= ==")
    @Schema(description = "比较符 >= <= ==")
    private String operator;

    @NotNull(message = "阈值不能为空")
    @Schema(description = "阈值")
    private BigDecimal threshold;

    @Schema(description = "Prometheus PromQL，为空表示不查指标")
    private String promql;

    @Schema(description = "观察窗口分钟数，0 或缺省表示即时查询")
    private Integer windowMinutes;
}
