package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 插件市场查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "插件市场查询")
public class PluginQuery extends Query {

    @Schema(description = "名称或编码关键字")
    private String keyword;

    @Schema(description = "分类")
    private String category;

    @Schema(description = "范围 OFFICIAL/THIRD_PARTY")
    private String scope;

    @Schema(description = "状态 1=上架 0=下架")
    private Integer status;
}
