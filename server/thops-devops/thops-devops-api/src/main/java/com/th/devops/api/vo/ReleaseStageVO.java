package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 发布阶段视图
 */
@Data
@Schema(description = "发布阶段")
public class ReleaseStageVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "阶段标识")
    private String stageKey;

    @Schema(description = "阶段名称")
    private String stageName;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "开始时间")
    private Date startedAt;

    @Schema(description = "结束时间")
    private Date finishedAt;

    @Schema(description = "耗时秒")
    private Integer duration;

    @Schema(description = "错误信息")
    private String errorMsg;

    @Schema(description = "退出码")
    private Integer exitCode;

    @Schema(description = "目标状态快照")
    private String targetState;

    @Schema(description = "日志")
    private String logSegment;
}
