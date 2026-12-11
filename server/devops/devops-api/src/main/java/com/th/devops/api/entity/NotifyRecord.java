package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 通知记录
 */
@Data
@TableName("dev_notify_record")
@EqualsAndHashCode(callSuper = true)
public class NotifyRecord extends BaseEntity {

    @TableId
    private Long id;

    private Long channelId;

    /**
     * 渠道类型，见 NotifyTypeEnum
     */
    private Integer channelType;

    /**
     * 事件，见 NotifyEventEnum
     */
    private Integer event;

    /**
     * 渲染后的消息体 JSON
     */
    private String payload;

    /**
     * 状态，见 NotifyStatusEnum
     */
    private Integer status;

    private Integer retry;

    private String errorMsg;

    private Date sentAt;
}
