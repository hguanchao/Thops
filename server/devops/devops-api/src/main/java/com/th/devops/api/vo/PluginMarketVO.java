package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 插件市场列表视图
 */
@Data
@Schema(description = "市场插件")
public class PluginMarketVO {

    @Schema(description = "插件id")
    private Long id;

    @Schema(description = "插件编码")
    private String code;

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

    @Schema(description = "市场评分")
    private BigDecimal rating;

    @Schema(description = "使用量")
    private Long usageCount;

    @Schema(description = "最新版本")
    private String latestVersion;
}
