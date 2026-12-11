package com.th.devops.api.dto.pipeline;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 阶段定义
 */
@Data
@Schema(description = "阶段定义")
public class StageDef {

    @Schema(description = "阶段标识")
    private String key;

    @Schema(description = "阶段名称")
    private String name;

    @Schema(description = "阶段类型 1~9")
    private Integer type;

    @Schema(description = "执行体 1=JENKINS 2=PLATFORM")
    private Integer executor;

    @Schema(description = "依赖的阶段标识")
    private List<String> dependsOn = new ArrayList<>();

    @Schema(description = "部署阶段绑定的环境id")
    private Long envId;

    @Schema(description = "部署策略 1=滚动 2=重启")
    private Integer strategy;

    @Schema(description = "阶段失败是否继续")
    private Boolean continueOnFail = false;

    @Schema(description = "阶段级参数")
    private Map<String, Object> with = new HashMap<>();

    @Schema(description = "画布坐标")
    private Position position;

    @Schema(description = "阶段内任务")
    private List<TaskDef> tasks = new ArrayList<>();
}
