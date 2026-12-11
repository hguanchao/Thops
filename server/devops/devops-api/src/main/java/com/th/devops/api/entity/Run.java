package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 流水线运行
 */
@Data
@TableName("dev_run")
@EqualsAndHashCode(callSuper = true)
public class Run extends BaseEntity {

    @TableId
    private Long id;

    private Long appId;

    private Long pipelineId;

    private Integer version;

    /**
     * 触发方式，见 TriggerTypeEnum
     */
    private Integer triggerType;

    private Long triggerUser;

    private String triggerAccount;

    private String commitSha;

    /**
     * 对比基线 commit
     */
    private String baseSha;

    private String commitMessage;

    private String branch;

    private Long envId;

    /**
     * 状态，见 RunStatusEnum
     */
    private Integer status;

    /**
     * 运行时 DSL 快照
     */
    private String definition;

    /**
     * 运行级变量 JSON
     */
    private String variables;

    private Integer buildNo;

    private Date queuedAt;

    private Date startedAt;

    private Date finishedAt;

    /**
     * 耗时（秒）
     */
    @TableField("duration_seconds")
    private Integer duration;

    private String errorMsg;

    private String deliveryId;
}
