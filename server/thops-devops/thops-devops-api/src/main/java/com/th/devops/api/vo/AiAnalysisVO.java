package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * AI 归因视图
 */
@Data
@Schema(description = "AI归因")
public class AiAnalysisVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "运行id")
    private Long runId;

    @Schema(description = "失败阶段")
    private String stageKey;

    @Schema(description = "根因分类")
    private Integer category;

    @Schema(description = "结论")
    private String conclusion;

    @Schema(description = "证据")
    private String evidence;

    @Schema(description = "建议")
    private String suggestion;

    @Schema(description = "置信度")
    private BigDecimal confidence;

    @Schema(description = "状态 0=待分析 1=已完成 2=跳过 3=失败")
    private Integer status;

    @Schema(description = "反馈 1=有用 2=无用")
    private Integer feedback;

    @Schema(description = "创建时间")
    private Date createTime;
}
