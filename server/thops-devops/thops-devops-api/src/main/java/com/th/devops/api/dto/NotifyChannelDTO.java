package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 通知渠道保存
 */
@Data
@Schema(description = "通知渠道")
public class NotifyChannelDTO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "名称")
    @NotBlank(message = "名称不能为空")
    private String name;

    @Schema(description = "类型 1=企微 2=钉钉")
    @NotNull(message = "渠道类型不能为空")
    private Integer type;

    @Schema(description = "发送方式 1=群机器人 2=应用消息/工作通知")
    private Integer sendMode;

    @Schema(description = "webhook地址，编辑时留空表示不修改")
    private String webhook;

    @Schema(description = "签名密钥，编辑时留空表示不修改")
    private String secret;

    @Schema(description = "应用消息配置，corpId/corpSecret/agentId 或 appKey/appSecret/agentId")
    private Map<String, String> config;

    @Schema(description = "接收人，企微|分隔，钉钉逗号分隔")
    private String targetUser;

    @Schema(description = "接收人来源 1=手动填写 2=按应用成员角色解析")
    private Integer targetMode;

    @Schema(description = "应用id，按成员选人时必填")
    private Long appId;

    @Schema(description = "应用成员角色编码，逗号分隔 OWNER/DEV/RELEASE")
    private List<String> memberRoles;

    @Schema(description = "环境类型 1=DEV 2=STAGING 3=PROD，空表示不限")
    private Integer envType;

    @Schema(description = "订阅事件编码")
    private List<Integer> events;

    @Schema(description = "是否启用")
    private Integer enabled;

    @Schema(description = "备注")
    private String remark;
}
