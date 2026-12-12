package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * 应用部署保存
 */
@Data
@Schema(description = "应用部署")
public class AppDeployDTO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "应用环境id")
    @NotNull(message = "环境不能为空")
    private Long envId;

    @Schema(description = "部署名称，环境内唯一")
    @NotBlank(message = "部署名称不能为空")
    private String name;

    @Schema(description = "主机地址，SSH/Docker 必填")
    private String host;

    @Schema(description = "SSH 端口，空表示 22")
    private Integer port;

    @Schema(description = "SSH 登录用户名")
    private String username;

    @Schema(description = "凭据：SSH password/privateKey/passphrase；Docker certPath；K8s kubeconfig/inCluster")
    private Map<String, Object> credential;

    @Schema(description = "部署参数")
    private Map<String, Object> deployParams;

    @Schema(description = "脚本来源 1=远程路径 2=手动脚本 3=流水线任务脚本")
    private Integer scriptMode;

    @Schema(description = "远程脚本路径")
    private String scriptPath;

    @Schema(description = "手动脚本内容，编辑时留空表示不修改")
    private String script;

    @Schema(description = "脚本解释器 bash/sh")
    private String scriptShell;

    @Schema(description = "失败后是否继续 0=否 1=是")
    private Integer continueOnError;
}
