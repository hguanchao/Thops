package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 流水线
 */
@Data
@TableName("dev_pipeline")
@EqualsAndHashCode(callSuper = true)
public class Pipeline extends BaseEntity {

    @TableId
    private Long id;

    private Long appId;

    private String code;

    private String name;

    /**
     * 状态 1=启用 0=停用
     */
    private Integer status;

    private Integer currentVersion;

    private String description;

    /**
     * 触发规则 JSON
     */
    private String triggerConfig;
}
