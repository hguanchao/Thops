package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 插件项目授权
 */
@Data
@Schema(description = "插件授权")
public class PluginGrantDTO {

    @NotNull(message = "插件id不能为空")
    @Schema(description = "插件id")
    private Long pluginId;

    @NotNull(message = "项目id不能为空")
    @Schema(description = "项目id")
    private Long projectId;
}
