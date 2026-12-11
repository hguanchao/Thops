package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 运行阶段
 */
@Data
@TableName("dev_run_stage")
@EqualsAndHashCode(callSuper = true)
public class RunStage extends BaseEntity {

    @TableId
    private Long id;

    private Long runId;

    private String stageKey;

    private String stageName;

    /**
     * 阶段类型，见 StageTypeEnum
     */
    private Integer stageType;

    /**
     * 执行体，见 ExecutorTypeEnum
     */
    private Integer executor;

    /**
     * 状态，见 StageStatusEnum
     */
    private Integer status;

    private Integer buildNo;

    private Integer orderNum;

    private Date startedAt;

    private Date finishedAt;

    /**
     * 耗时（秒）
     */
    @TableField("duration_seconds")
    private Integer duration;

    private String errorMsg;
}
