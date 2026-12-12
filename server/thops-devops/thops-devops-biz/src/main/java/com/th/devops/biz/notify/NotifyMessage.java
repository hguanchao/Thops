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
     * 关联环境类型，空表示不限
     */
    private Integer envType;

    /**
     * 钉钉卡片正文
     */
    private String dingText;

    /**
     * 审批操作链接
     */
    private String wecomApproveUrl;

    private String wecomRejectUrl;

    private String dingApproveUrl;

    private String dingRejectUrl;
}
