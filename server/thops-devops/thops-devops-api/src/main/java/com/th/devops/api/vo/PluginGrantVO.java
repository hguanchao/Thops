package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 插件授权视图
 */
@Data
@Schema(description = "插件授权")
public class PluginGrantVO {

    @Schema(description = "授权id")
    private Long id;

    @Schema(description = "插件id")
    private Long pluginId;

    @Schema(description = "项目id")
    private Long projectId;

    @Schema(description = "项目名称")
    private String projectName;
}
