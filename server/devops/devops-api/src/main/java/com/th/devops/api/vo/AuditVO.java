package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 审计视图
 */
@Data
@Schema(description = "审计记录")
public class AuditVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "用户id")
    private Long userId;

    @Schema(description = "用户账号")
    private String userAccount;

    @Schema(description = "动作")
    private String action;

    @Schema(description = "对象")
    private String target;

    @Schema(description = "对象id")
    private String targetId;

    @Schema(description = "变更前")
    private String beforeValue;

    @Schema(description = "变更后")
    private String afterValue;

    @Schema(description = "IP")
    private String ip;

    @Schema(description = "时间")
    private Date createTime;
}
