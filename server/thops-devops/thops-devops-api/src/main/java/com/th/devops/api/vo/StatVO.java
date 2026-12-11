package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

/**
 * 每日统计视图
 */
@Data
@Schema(description = "每日统计")
public class StatVO {

    @Schema(description = "日期")
    private LocalDate statDate;

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "构建总数")
    private Integer total;

    @Schema(description = "成功数")
    private Integer success;

    @Schema(description = "平均时长秒")
    private Integer avgDuration;

    @Schema(description = "P95时长秒")
    private Integer p95Duration;

    @Schema(description = "发布总数")
    private Integer releaseTotal;

    @Schema(description = "发布失败数")
    private Integer releaseFail;

    @Schema(description = "回滚次数")
    private Integer rollback;

    @Schema(description = "发布平均耗时秒")
    private Integer avgReleaseDuration;

    @Schema(description = "成功率")
    private Double successRate;

    @Schema(description = "发布失败率")
    private Double releaseFailRate;
}
