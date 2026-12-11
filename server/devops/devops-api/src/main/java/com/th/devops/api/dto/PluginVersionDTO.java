package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 插件版本注册（版本不可变）
 */
@Data
@Schema(description = "插件版本注册")
public class PluginVersionDTO {

    @NotNull(message = "插件id不能为空")
    @Schema(description = "插件id")
    private Long pluginId;

    @NotBlank(message = "版本号不能为空")
    @Schema(description = "版本号")
    private String version;

    @Schema(description = "参数 JSON Schema")
    private String paramSchema;

    @Schema(description = "插件镜像地址")
    private String image;

    @Schema(description = "版本说明")
    private String remark;
}
