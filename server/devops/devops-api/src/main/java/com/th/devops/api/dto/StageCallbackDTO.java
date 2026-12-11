package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * Jenkins 阶段回调
 */
@Data
@Schema(description = "阶段回调")
public class StageCallbackDTO {

    @Schema(description = "运行id")
    private Long runId;

    @Schema(description = "阶段标识")
    private String stageKey;

    @Schema(description = "Jenkins buildNo")
    private Integer buildNo;

    @Schema(description = "阶段状态 0~5")
    private Integer status;

    @Schema(description = "退出码")
    private Integer exitCode;

    @Schema(description = "开始时间，ISO / yyyy-MM-dd HH:mm:ss / 毫秒时间戳")
    private String startedAt;

    @Schema(description = "结束时间")
    private String finishedAt;

    @Schema(description = "日志尾部")
    private String logTail;

    @Schema(description = "任务结果")
    private List<CallbackTaskDTO> tasks;
}
