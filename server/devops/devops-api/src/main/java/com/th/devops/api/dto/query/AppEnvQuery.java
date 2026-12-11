package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 应用-环境绑定查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppEnvQuery extends Query {

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "环境id")
    private Long envId;
}
