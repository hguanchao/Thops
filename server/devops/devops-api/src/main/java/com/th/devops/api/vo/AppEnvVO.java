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
}
