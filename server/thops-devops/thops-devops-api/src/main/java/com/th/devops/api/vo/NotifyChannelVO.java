package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 通知渠道视图
 */
@Data
@Schema(description = "通知渠道")
public class NotifyChannelVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "类型")
    private Integer type;

    @Schema(description = "发送方式 1=群机器人 2=应用消息/工作通知")
    private Integer sendMode;

    @Schema(description = "webhook掩码")
    private String webhookMask;

    @Schema(description = "是否已配置签名密钥")
    private Boolean secretConfigured;

    @Schema(description = "是否已配置应用消息参数")
    private Boolean configConfigured;

    @Schema(description = "接收人")
    private String targetUser;

    @Schema(description = "接收人来源 1=手动填写 2=按应用成员角色解析")
    private Integer targetMode;

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "应用成员角色编码")
    private List<String> memberRoles;

    @Schema(description = "环境id")
    private Long envId;

    @Schema(description = "环境名称")
    private String envName;

    @Schema(description = "订阅事件")
    private List<Integer> events;

    @Schema(description = "是否启用")
    private Integer enabled;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    private Date createTime;
}
