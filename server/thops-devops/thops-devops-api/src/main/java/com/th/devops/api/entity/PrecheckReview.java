package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 预检审查结果
 */
@Data
@TableName("dev_precheck_review")
@EqualsAndHashCode(callSuper = true)
public class PrecheckReview extends BaseEntity {

    @TableId
    private Long id;

    private Long runId;

    private String stageKey;

    /**
     * 来源 1=AI 2=内置兜底
     */
    private Integer source;

    /**
     * 状态 1=通过 2=不通过 3=异常
     */
    private Integer status;

    private String severity;

    private String summary;

    private String findings;

    private String rawResponse;

    private String errorMsg;
}
