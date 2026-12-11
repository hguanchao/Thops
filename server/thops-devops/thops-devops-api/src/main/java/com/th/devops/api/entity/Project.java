package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 项目
 */
@Data
@TableName("dev_project")
@EqualsAndHashCode(callSuper = true)
public class Project extends BaseEntity {

    @TableId
    private Long id;

    private String code;

    private String name;

    private String description;

    /**
     * 项目并发运行配额
     */
    private Integer maxConcurrency;

    /**
     * 制品大小上限(MB)
     */
    private Integer maxArtifactMb;
}
