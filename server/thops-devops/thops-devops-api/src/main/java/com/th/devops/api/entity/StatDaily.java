package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 每日统计预聚合
 */
@Data
@TableName("dev_stat_daily")
@EqualsAndHashCode(callSuper = true)
public class StatDaily extends BaseEntity {

    @TableId
    private Long id;

    private LocalDate statDate;

    private Long appId;

    /**
     * 构建总数
     */
    @TableField("total_count")
    private Integer total;

    /**
     * 构建成功数
     */
    @TableField("success_count")
    private Integer success;

    /**
     * 构建平均耗时（秒）
     */
    @TableField("avg_duration_seconds")
    private Integer avgDuration;

    /**
     * 构建P95耗时（秒）
     */
    @TableField("p95_duration_seconds")
    private Integer p95Duration;

    /**
     * 发布总数
     */
    @TableField("release_total_count")
    private Integer releaseTotal;

    /**
     * 发布失败数
     */
    @TableField("release_fail_count")
    private Integer releaseFail;

    /**
     * 回滚次数
     */
    @TableField("rollback_count")
    private Integer rollback;

    /**
     * 发布平均耗时（秒）
     */
    @TableField("avg_release_duration_seconds")
    private Integer avgReleaseDuration;
}
