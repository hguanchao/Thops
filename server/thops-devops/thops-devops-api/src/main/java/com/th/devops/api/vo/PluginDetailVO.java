package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 插件详情视图
 */
@Data
@Schema(description = "插件详情")
public class PluginDetailVO {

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

    @Schema(description = "版本列表")
    private List<PluginVersionVO> versions;

    @Schema(description = "已授权项目id")
    private List<Long> projectIds;
}
