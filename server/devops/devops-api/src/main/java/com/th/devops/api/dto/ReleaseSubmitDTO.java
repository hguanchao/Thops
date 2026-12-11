package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 发布单提交
 */
@Data
@Schema(description = "发布单")
public class ReleaseSubmitDTO {

    @Schema(description = "应用id")
    @NotNull(message = "应用不能为空")
    private Long appId;

    @Schema(description = "环境id")
    @NotNull(message = "环境不能为空")
    private Long envId;

    @Schema(description = "制品id")
    @NotNull(message = "制品不能为空")
    private Long artifactId;

    @Schema(description = "发布策略 1=滚动 2=重启")
    private Integer strategy;

    @Schema(description = "变更说明")
    private String changeDesc;
}
