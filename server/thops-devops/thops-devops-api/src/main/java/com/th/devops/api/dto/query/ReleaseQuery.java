package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 发布单查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ReleaseQuery extends Query {

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "环境id")
    private Long envId;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "类型 1=发布 2=回滚")
    private Integer type;

    @Schema(description = "开始时间")
    private String startTime;

    @Schema(description = "结束时间")
    private String endTime;
}
