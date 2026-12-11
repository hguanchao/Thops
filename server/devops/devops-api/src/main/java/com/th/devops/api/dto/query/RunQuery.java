package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 运行查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RunQuery extends Query {

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "流水线id")
    private Long pipelineId;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "分支")
    private String branch;

    @Schema(description = "触发方式")
    private Integer triggerType;

    @Schema(description = "开始时间 yyyy-MM-dd HH:mm:ss")
    private String startTime;

    @Schema(description = "结束时间 yyyy-MM-dd HH:mm:ss")
    private String endTime;
}
