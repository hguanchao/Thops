package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 运行阶段视图
 */
@Data
@Schema(description = "运行阶段")
public class RunStageVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "阶段标识")
    private String stageKey;

    @Schema(description = "阶段名称")
    private String stageName;

    @Schema(description = "阶段类型")
    private Integer stageType;

    @Schema(description = "执行体")
    private Integer executor;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "buildNo")
    private Integer buildNo;

    @Schema(description = "开始时间")
    private Date startedAt;

    @Schema(description = "结束时间")
    private Date finishedAt;

    @Schema(description = "耗时秒")
    private Integer duration;

    @Schema(description = "错误信息")
    private String errorMsg;

    @Schema(description = "任务列表")
    private List<RunTaskVO> tasks;
}
