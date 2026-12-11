package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * CLI 插件发布元信息
 */
@Data
@Schema(description = "CLI 插件发布")
public class PluginPublishDTO {

    @NotBlank(message = "插件编码不能为空")
    @Schema(description = "插件编码")
    private String code;

    @NotBlank(message = "插件名称不能为空")
    @Schema(description = "插件名称")
    private String name;

    @Schema(description = "范围 OFFICIAL/THIRD_PARTY")
    private String scope;

    @Schema(description = "分类")
    private String category;

    @Schema(description = "适用阶段类型编码，逗号分隔")
    private String stageTypes;

    @Schema(description = "插件描述")
    private String description;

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
