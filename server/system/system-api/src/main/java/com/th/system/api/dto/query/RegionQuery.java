package com.th.system.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class RegionQuery extends Query {

    @Schema(description = "父级区域id，懒加载时传当前展开行的id；为 0 表示取根节点")
    private Long parentId;

    @Schema(description = "区域名称")
    private String name;

    /**
     * 搜索关键字，匹配区域名称或编码；与 parentId 互斥，不传时跨层级检索，编码前缀可收敛到子树
     */
    @Schema(description = "搜索关键字（匹配名称或编码）")
    private String keyword;

    @Schema(description = "状态 0=禁用 1=正常")
    private Integer status;
}
