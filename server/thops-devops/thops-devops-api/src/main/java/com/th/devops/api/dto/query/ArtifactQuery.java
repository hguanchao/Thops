package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 制品查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ArtifactQuery extends Query {

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "分支")
    private String branch;

    @Schema(description = "是否晋级")
    private Integer promoted;

    @Schema(description = "开始时间")
    private String startTime;

    @Schema(description = "结束时间")
    private String endTime;
}
