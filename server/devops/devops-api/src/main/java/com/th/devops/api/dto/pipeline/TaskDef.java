package com.th.devops.api.dto.pipeline;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * 任务定义
 */
@Data
@Schema(description = "任务定义")
public class TaskDef {

    @Schema(description = "任务标识")
    private String key;

    @Schema(description = "插件编码")
    private String plugin;

    @Schema(description = "任务参数")
    private Map<String, Object> with = new HashMap<>();

    @Schema(description = "超时秒数")
    private Integer timeout = 600;

    @Schema(description = "任务失败是否继续")
    private Boolean continueOnFail = false;
}
