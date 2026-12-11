package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 门禁豁免申请
 */
@Data
@Schema(description = "门禁豁免")
public class GateExemptDTO {

    @Schema(description = "发布id")
    @NotNull(message = "发布不能为空")
    private Long releaseId;

    @Schema(description = "豁免指标")
    private Integer metric;

    @Schema(description = "申请原因")
    @NotBlank(message = "豁免原因不能为空")
    private String reason;
}
