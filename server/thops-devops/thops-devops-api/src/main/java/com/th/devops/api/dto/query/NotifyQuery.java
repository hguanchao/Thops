package com.th.devops.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 通知记录查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class NotifyQuery extends Query {

    @Schema(description = "渠道id")
    private Long channelId;

    @Schema(description = "渠道类型")
    private Integer channelType;

    @Schema(description = "事件")
    private Integer event;

    @Schema(description = "状态")
    private Integer status;
}
