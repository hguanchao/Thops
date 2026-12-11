package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 环境
 */
@Data
@TableName("dev_env")
@EqualsAndHashCode(callSuper = true)
public class Env extends BaseEntity {

    @TableId
    private Long id;

    private String code;

    private String name;

    /**
     * 类型，见 EnvTypeEnum
     */
    private Integer type;

    /**
     * 是否需要审批 0=否 1=是
     */
    private Integer requireApproval;

    /**
     * 发布窗口 HH:mm-HH:mm
     */
    private String releaseWindow;

    /**
     * 审批流配置 JSON
     */
    private String approverConfig;

    /**
     * 发布门禁配置 JSON
     */
    private String gateConfig;

    private Integer sort;

    private Integer status;
}
