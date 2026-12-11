package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 发布阶段
 */
@Data
@TableName("dev_release_stage")
@EqualsAndHashCode(callSuper = true)
public class ReleaseStage extends BaseEntity {

    @TableId
    private Long id;

    private Long releaseId;

    private String stageKey;

    private String stageName;

    /**
     * 状态，见 StageStatusEnum
     */
    private Integer status;

    private Integer orderNum;

    private String logSegment;

    private Date startedAt;

    private Date finishedAt;

    /**
     * 耗时（秒）
     */
    @TableField("duration_seconds")
    private Integer duration;

    /**
     * 退出码
     */
    private Integer exitCode;

    /**
     * 目标状态快照 JSON
     */
    private String targetState;

    private String errorMsg;
}
