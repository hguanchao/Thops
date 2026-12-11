package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 应用手动触发
 */
@Data
@Schema(description = "应用触发构建")
public class RunStartDTO {

    @Schema(description = "应用id")
    @NotNull(message = "应用不能为空")
    private Long appId;

    @Schema(description = "流水线id，为空取应用主流水线")
    private Long pipelineId;

    @Schema(description = "分支，为空取应用默认分支")
    private String branch;

    @Schema(description = "环境id，仅部署阶段需要")
    private Long envId;

    @Schema(description = "提交SHA，可选")
    private String commitSha;
}
