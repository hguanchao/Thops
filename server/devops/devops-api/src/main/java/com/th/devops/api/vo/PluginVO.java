package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 内置插件视图
 */
@Data
@Schema(description = "任务插件")
public class PluginVO {

    @Schema(description = "插件编码")
    private String code;

    @Schema(description = "插件名称")
    private String name;

    @Schema(description = "适用阶段类型")
    private List<Integer> stageTypes;

    @Schema(description = "参数 JSON Schema")
    private Map<String, Object> schema;

    @Schema(description = "说明")
    private String description;
}
