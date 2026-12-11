package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 审批查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ApprovalQuery extends Query {

    @Schema(description = "发布id")
    private Long releaseId;

    @Schema(description = "运行id")
    private Long runId;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "类型")
    private Integer type;

    @Schema(description = "渠道")
    private Integer channel;
}
