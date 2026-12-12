package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 应用环境：一个应用的一个环境
 */
@Data
@TableName("dev_app_env")
@EqualsAndHashCode(callSuper = true)
public class AppEnv extends BaseEntity {

    @TableId
    private Long id;

    private Long appId;

    /**
     * 环境编码，应用内唯一
     */
    private String code;

    private String name;

    /**
     * 环境类型，见 EnvTypeEnum
     */
    private Integer type;

    /**
     * 部署方式，见 DeployTypeEnum
     */
    private Integer deployType;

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

    /**
     * 冒烟测试地址
     */
    private String smokeUrl;

    /**
     * 冒烟期望的 HTTP 状态码
     */
    private Integer smokeExpectStatus;

    private Integer sort;

    private Integer status;
}
