package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 流水线版本快照
 */
@Data
@TableName("dev_pipeline_version")
@EqualsAndHashCode(callSuper = true)
public class PipelineVersion extends BaseEntity {

    @TableId
    private Long id;

    private Long pipelineId;

    private Integer version;

    /**
     * 编排 DSL JSON
     */
    private String definition;

    /**
     * 是否锁定 0=否 1=是
     */
    private Integer locked;

    private String remark;
}
