package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 插件版本视图
 */
@Data
@Schema(description = "插件版本")
public class PluginVersionVO {

    @Schema(description = "版本id")
    private Long id;

    @Schema(description = "版本号")
    private String version;

    @Schema(description = "参数 JSON Schema")
    private String paramSchema;

    @Schema(description = "插件镜像地址")
    private String image;

    @Schema(description = "版本说明")
    private String remark;

    @Schema(description = "创建时间")
    private java.util.Date createTime;
}
