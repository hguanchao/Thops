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
     * 发送方式 1=群机器人 2=应用消息/工作通知
     */
    private Integer sendMode;

    /**
     * webhook AES-GCM 密文
     */
    private String webhookCipher;

    /**
     * 签名密钥 AES-GCM 密文
     */
    private String secretCipher;

    /**
     * 应用消息/工作通知配置 AES-GCM 密文 JSON
     */
    private String configCipher;

    /**
     * 接收人
     */
    private String targetUser;

    /**
     * 接收人来源 1=手动填写 2=按应用成员角色解析
     */
    private Integer targetMode;

    /**
     * 应用id，target_mode=2 时必填
     */
    private Long appId;

    /**
     * 应用成员角色编码，逗号分隔
     */
    private String memberRoles;

    /**
     * 环境类型，空表示不限
     */
    private Integer envType;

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
