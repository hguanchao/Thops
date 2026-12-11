package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * 应用-环境绑定保存
 */
@Data
@Schema(description = "应用环境绑定")
public class AppEnvDTO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "应用id")
    @NotNull(message = "应用不能为空")
    private Long appId;

    @Schema(description = "环境id")
    @NotNull(message = "环境不能为空")
    private Long envId;

    @Schema(description = "部署目标id")
    private Long targetId;

    @Schema(description = "部署参数")
    private Map<String, Object> deployParams;
}
