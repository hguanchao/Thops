package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 应用部署查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppDeployQuery extends Query {

    @Schema(description = "应用环境id")
    private Long envId;

    @Schema(description = "部署名称")
    private String name;
}
