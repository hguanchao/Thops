package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 审计查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AuditQuery extends Query {

    @Schema(description = "用户id")
    private Long userId;

    @Schema(description = "动作")
    private String action;

    @Schema(description = "对象")
    private String target;

    @Schema(description = "对象id")
    private String targetId;

    @Schema(description = "开始时间")
    private String startTime;

    @Schema(description = "结束时间")
    private String endTime;
}
