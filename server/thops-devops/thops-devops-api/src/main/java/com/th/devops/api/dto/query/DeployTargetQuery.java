package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 部署目标查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DeployTargetQuery extends Query {

    @Schema(description = "环境id")
    private Long envId;

    @Schema(description = "类型")
    private Integer type;

    @Schema(description = "名称")
    private String name;
}
