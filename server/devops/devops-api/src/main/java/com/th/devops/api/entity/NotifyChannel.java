package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 通知渠道
 */
@Data
@TableName("dev_notify_channel")
@EqualsAndHashCode(callSuper = true)
public class NotifyChannel extends BaseEntity {

    @TableId
    private Long id;

    private String name;

    /**
     * 类型，见 NotifyTypeEnum
     */
    private Integer type;

    /**
     * webhook AES-GCM 密文
     */
    private String webhookCipher;

    /**
     * 签名密钥 AES-GCM 密文
     */
    private String secretCipher;

    /**
     * 订阅事件编码，逗号分隔，空表示全部
     */
    @TableField("event_codes")
    private String events;

    /**
     * 是否启用 0=否 1=是
     */
    private Integer enabled;

    private String remark;
}
