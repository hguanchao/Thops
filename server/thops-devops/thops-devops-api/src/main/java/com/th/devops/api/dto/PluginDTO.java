package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 插件注册/编辑
 */
@Data
@Schema(description = "插件注册")
public class PluginDTO {

    @Schema(description = "id")
    private Long id;

    @NotBlank(message = "插件编码不能为空")
    @Schema(description = "插件编码")
    private String code;

    @NotBlank(message = "插件名称不能为空")
    @Schema(description = "插件名称")
    private String name;

    @Schema(description = "范围 OFFICIAL/THIRD_PARTY")
    private String scope;

    @Schema(description = "是否官方 0=否 1=是")
    private Integer official;

    @Schema(description = "状态 1=上架 0=下架")
    private Integer status;

    @Schema(description = "分类")
    private String category;

    @Schema(description = "适用阶段类型编码，逗号分隔")
    private String stageTypes;

    @Schema(description = "插件描述")
    private String description;
}
