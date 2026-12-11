package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 任务日志
 */
@Data
@Schema(description = "任务日志")
public class RunTaskLogVO {

    @Schema(description = "任务id")
    private Long taskId;

    @Schema(description = "阶段标识")
    private String stageKey;

    @Schema(description = "任务标识")
    private String taskKey;

    @Schema(description = "插件编码")
    private String plugin;

    @Schema(description = "日志内容")
    private String content;

    @Schema(description = "是否截断")
    private Boolean truncated;

    @Schema(description = "更新时间")
    private Date updateTime;
}
