package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * 应用-环境绑定视图
 */
@Data
@Schema(description = "应用环境绑定")
public class AppEnvVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "应用名称")
    private String appName;

    @Schema(description = "环境id")
    private Long envId;

    @Schema(description = "环境编码")
    private String envCode;

    @Schema(description = "环境名称")
    private String envName;

    @Schema(description = "环境类型")
    private Integer envType;

    @Schema(description = "部署目标id")
    private Long targetId;

    @Schema(description = "部署目标名称")
    private String targetName;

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

    @Schema(description = "单机失败后是否继续")
    private Integer continueOnError;
}
