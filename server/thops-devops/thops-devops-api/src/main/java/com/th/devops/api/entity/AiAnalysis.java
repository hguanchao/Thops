package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * AI 失败归因
 */
@Data
@TableName("dev_ai_analysis")
@EqualsAndHashCode(callSuper = true)
public class AiAnalysis extends BaseEntity {

    @TableId
    private Long id;

    private Long runId;

    private String stageKey;

    /**
     * 根因分类，见 AiCategoryEnum
     */
    private Integer category;

    private String conclusion;

    private String evidence;

    private String suggestion;

    private BigDecimal confidence;

    private String rawResponse;

    /**
     * 状态，见 AiStatusEnum
     */
    private Integer status;

    /**
     * 反馈 1=有用 2=无用
     */
    private Integer feedback;

    private Long feedbackUser;
}
