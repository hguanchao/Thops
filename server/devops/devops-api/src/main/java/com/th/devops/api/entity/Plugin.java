package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 插件（二期）
 */
@Data
@TableName("dev_plugin")
@EqualsAndHashCode(callSuper = true)
public class Plugin extends BaseEntity {

    @TableId
    private Long id;

    private String code;

    private String name;

    private String scope;

    /**
     * 是否官方 0=否 1=是
     */
    private Integer official;

    private Integer status;

    private String description;
}
