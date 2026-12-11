package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 门禁结果查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class GateQuery extends Query {

    @Schema(description = "范围")
    private Integer scope;

    @Schema(description = "运行id")
    private Long runId;

    @Schema(description = "发布id")
    private Long releaseId;

    @Schema(description = "是否通过")
    private Integer passed;
}
