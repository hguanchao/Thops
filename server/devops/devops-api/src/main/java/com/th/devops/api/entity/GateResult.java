package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 门禁结果
 */
@Data
@TableName("dev_gate_result")
@EqualsAndHashCode(callSuper = true)
public class GateResult extends BaseEntity {

    @TableId
    private Long id;

    /**
     * 范围，见 GateScopeEnum
     */
    private Integer scope;

    private Long runId;

    private Long releaseId;

    private String stageKey;

    private String taskKey;

    /**
     * 指标，见 GateMetricEnum
     */
    private Integer metric;

    /**
     * 比较符 >= <= ==
     */
    @TableField("compare_operator")
    private String operator;

    private BigDecimal threshold;

    private BigDecimal actual;

    /**
     * 是否通过 0=否 1=是
     */
    private Integer passed;

    /**
     * 来源 JENKINS/PLATFORM/EXEMPT
     */
    private String source;

    private String reportUrl;

    private String detail;
}
