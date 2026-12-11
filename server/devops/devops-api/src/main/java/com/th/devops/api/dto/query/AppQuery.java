package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 应用查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppQuery extends Query {

    @Schema(description = "项目id")
    private Long projectId;

    @Schema(description = "编码")
    private String code;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "代码源id")
    private Long repoId;
}
