package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 发布单
 */
@Data
@TableName("dev_release")
@EqualsAndHashCode(callSuper = true)
public class Release extends BaseEntity {

    @TableId
    private Long id;

    private Long appId;

    private Long envId;

    private Long artifactId;

    /**
     * 类型，见 ReleaseTypeEnum
     */
    private Integer type;

    /**
     * 状态，见 ReleaseStatusEnum
     */
    private Integer status;

    /**
     * 策略，见 ReleaseStrategyEnum
     */
    private Integer strategy;

    private String changeDesc;

    /**
     * 发起人用户id
     */
    @TableField("operator_id")
    private Long operator;

    /**
     * 部署方式快照，见 DeployTypeEnum
     */
    private Integer deployType;

    /**
     * 冒烟测试地址快照
     */
    private String smokeUrl;

    /**
     * 冒烟期望的 HTTP 状态码快照
     */
    private Integer smokeExpectStatus;

    private Long rollbackFrom;

    private Date startedAt;

    private Date finishedAt;

    /**
     * 耗时（秒）
     */
    @TableField("duration_seconds")
    private Integer duration;

    private String errorMsg;
}
