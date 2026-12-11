package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 预检审查视图
 */
@Data
@Schema(description = "预检审查")
public class PrecheckReviewVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "运行id")
    private Long runId;

    @Schema(description = "阶段标识")
    private String stageKey;

    @Schema(description = "来源 1=AI 2=内置兜底")
    private Integer source;

    @Schema(description = "状态 1=通过 2=不通过 3=异常")
    private Integer status;

    @Schema(description = "风险等级")
    private String severity;

    @Schema(description = "结论")
    private String summary;

    @Schema(description = "发现列表")
    private List<Finding> findings;

    @Schema(description = "创建时间")
    private Date createTime;

    /**
     * 单条发现
     */
    @Data
    @Schema(description = "审查发现")
    public static class Finding {
        private String file;
        private String issue;
        private String suggestion;
    }
}
