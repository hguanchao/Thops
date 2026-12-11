package com.th.devops.api.entity;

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

    private Integer total;

    private Integer success;

    private Integer avgDuration;

    private Integer p95Duration;

    private Integer releaseTotal;

    private Integer releaseFail;

    private Integer rollback;
}
