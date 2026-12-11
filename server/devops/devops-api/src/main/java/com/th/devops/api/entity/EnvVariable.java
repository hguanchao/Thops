package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 环境变量
 */
@Data
@TableName("dev_env_variable")
@EqualsAndHashCode(callSuper = true)
public class EnvVariable extends BaseEntity {

    @TableId
    private Long id;

    private Long envId;

    private String groupCode;

    /**
     * 变量名，数据库列名 key 为保留字，显式映射
     */
    @TableField("key")
    private String key;

    private String valueCipher;

    /**
     * 是否敏感 0=否 1=是
     */
    private Integer secret;

    private String remark;
}
