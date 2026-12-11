package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 环境变量查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class EnvVariableQuery extends Query {

    @Schema(description = "环境id")
    private Long envId;

    @Schema(description = "变量组编码")
    private String groupCode;

    @Schema(description = "变量名")
    private String key;

    @Schema(description = "是否敏感")
    private Integer secret;
}
