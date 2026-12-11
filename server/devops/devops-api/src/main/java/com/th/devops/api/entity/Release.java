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
     * 部署参数快照
     */
    private String deployParams;

    /**
     * 脚本来源快照
     */
    private Integer deployScriptMode;

    /**
     * 远程脚本路径快照
     */
    private String deployScriptPath;

    /**
     * 手动脚本内容密文快照
     */
    private String deployScriptCipher;

    /**
     * 脚本解释器快照
     */
    private String deployScriptShell;

    /**
     * 单机失败后是否继续快照
     */
    private Integer continueOnError;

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
