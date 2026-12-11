package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 应用环境状态
 */
@Data
@Schema(description = "应用环境状态")
public class AppEnvStatusVO {

    @Schema(description = "环境id")
    private Long envId;

    @Schema(description = "环境编码")
    private String envCode;

    @Schema(description = "环境名称")
    private String envName;

    @Schema(description = "最近发布id")
    private Long releaseId;

    @Schema(description = "最近发布状态")
    private Integer status;

    @Schema(description = "最近部署时间")
    private java.util.Date deployedAt;
}
