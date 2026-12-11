package com.th.devops.biz.notify;

import lombok.Data;

/**
 * 通知消息体，序列化后存 dev_notify_record.payload
 */
@Data
public class NotifyMessage {

    /**
     * 事件实例id，用于重试时判断渠道是否已成功
     */
    private String eventId;

    private String title;

    private String content;

    /**
     * 关联环境id，空表示全局事件
     */
    private Long envId;
}
