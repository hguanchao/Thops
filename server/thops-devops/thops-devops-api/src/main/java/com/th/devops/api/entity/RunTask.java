package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 运行任务
 */
@Data
@TableName("dev_run_task")
@EqualsAndHashCode(callSuper = true)
public class RunTask extends BaseEntity {

    @TableId
    private Long id;

    private Long runId;

    private Long stageId;

    private String taskKey;

    private String plugin;

    /**
     * 部署配置id，部署任务按部署展开
     */
    private Long deployId;

    /**
     * 部署名称快照
     */
    private String deployName;

    /**
     * 任务参数 JSON
     */
    private String params;

    /**
     * 状态，见 StageStatusEnum
     */
    private Integer status;

    private Integer exitCode;

    /**
     * 日志分段，单段 ≤ 200KB
     */
    private String logSegment;

    private Date startedAt;

    private Date finishedAt;

    /**
     * 耗时（秒）
     */
    @TableField("duration_seconds")
    private Integer duration;
}
