package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 插件版本（二期）
 */
@Data
@TableName("dev_plugin_version")
@EqualsAndHashCode(callSuper = true)
public class PluginVersion extends BaseEntity {

    @TableId
    private Long id;

    private Long pluginId;

    private String version;

    /**
     * 参数 JSON Schema
     */
    private String paramSchema;

    private String image;

    private String remark;
}
