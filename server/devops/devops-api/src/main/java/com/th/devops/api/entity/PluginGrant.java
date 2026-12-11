package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 插件授权（二期）
 */
@Data
@TableName("dev_plugin_grant")
@EqualsAndHashCode(callSuper = true)
public class PluginGrant extends BaseEntity {

    @TableId
    private Long id;

    private Long pluginId;

    private Long projectId;
}
