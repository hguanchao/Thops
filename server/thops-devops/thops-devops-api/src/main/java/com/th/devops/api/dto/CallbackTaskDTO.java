package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 回调中的任务结果
 */
@Data
@Schema(description = "任务结果")
public class CallbackTaskDTO {

    @Schema(description = "任务标识")
    private String taskKey;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "退出码")
    private Integer exitCode;

    @Schema(description = "日志")
    private String log;
}
