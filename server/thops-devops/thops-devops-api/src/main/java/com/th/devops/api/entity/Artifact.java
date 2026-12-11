package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 制品
 */
@Data
@TableName("dev_artifact")
@EqualsAndHashCode(callSuper = true)
public class Artifact extends BaseEntity {

    @TableId
    private Long id;

    private Long appId;

    private Long runId;

    private String registry;

    private String image;

    private String tag;

    private String digest;

    /**
     * 镜像大小（字节）
     */
    @TableField("size_bytes")
    private Long size;

    private String commitSha;

    private String branch;

    /**
     * 是否晋级 0=否 1=是
     */
    private Integer promoted;
}
