package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 门禁结果视图
 */
@Data
@Schema(description = "门禁结果")
public class GateResultVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "范围")
    private Integer scope;

    @Schema(description = "运行id")
    private Long runId;

    @Schema(description = "发布id")
    private Long releaseId;

    @Schema(description = "阶段标识")
    private String stageKey;

    @Schema(description = "任务标识")
    private String taskKey;

    @Schema(description = "指标")
    private Integer metric;

    @Schema(description = "比较符")
    private String operator;

    @Schema(description = "阈值")
    private BigDecimal threshold;

    @Schema(description = "实际值")
    private BigDecimal actual;

    @Schema(description = "是否通过")
    private Integer passed;

    @Schema(description = "来源")
    private String source;

    @Schema(description = "报告链接")
    private String reportUrl;

    @Schema(description = "明细")
    private String detail;

    @Schema(description = "创建时间")
    private Date createTime;
}
