package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 通知记录视图
 */
@Data
@Schema(description = "通知记录")
public class NotifyRecordVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "渠道id")
    private Long channelId;

    @Schema(description = "渠道类型")
    private Integer channelType;

    @Schema(description = "事件")
    private Integer event;

    @Schema(description = "消息体")
    private String payload;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "重试次数")
    private Integer retry;

    @Schema(description = "错误信息")
    private String errorMsg;

    @Schema(description = "发送时间")
    private Date sentAt;

    @Schema(description = "创建时间")
    private Date createTime;
}
