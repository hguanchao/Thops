package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;
import java.util.Map;

/**
 * 应用部署视图，凭据回掩码
 */
@Data
@Schema(description = "应用部署")
public class AppDeployVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "应用环境id")
    private Long envId;

    @Schema(description = "部署方式 1=SSH 2=Docker 3=K8s")
    private Integer deployType;

    @Schema(description = "部署名称")
    private String name;

    @Schema(description = "主机地址")
    private String host;

    @Schema(description = "端口")
    private Integer port;

    @Schema(description = "登录用户名")
    private String username;

    @Schema(description = "凭据（敏感字段为掩码）")
    private Map<String, Object> credential;

    @Schema(description = "部署参数")
    private Map<String, Object> deployParams;

    @Schema(description = "脚本来源 1=远程路径 2=手动脚本 3=流水线任务脚本")
    private Integer scriptMode;

    @Schema(description = "远程脚本路径")
    private String scriptPath;

    @Schema(description = "是否已配置手动脚本")
    private Boolean scriptConfigured;

    @Schema(description = "脚本解释器")
    private String scriptShell;

    @Schema(description = "失败后是否继续")
    private Integer continueOnError;

    @Schema(description = "创建时间")
    private Date createTime;
}
