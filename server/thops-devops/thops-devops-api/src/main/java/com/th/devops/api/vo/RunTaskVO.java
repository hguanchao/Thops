package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 运行任务视图
 */
@Data
@Schema(description = "运行任务")
public class RunTaskVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "任务标识")
    private String taskKey;

    @Schema(description = "插件编码")
    private String plugin;

    @Schema(description = "部署配置id")
    private Long deployId;

    @Schema(description = "部署名称")
    private String deployName;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "退出码")
    private Integer exitCode;

    @Schema(description = "开始时间")
    private Date startedAt;

    @Schema(description = "结束时间")
    private Date finishedAt;

    @Schema(description = "耗时秒")
    private Integer duration;
}
