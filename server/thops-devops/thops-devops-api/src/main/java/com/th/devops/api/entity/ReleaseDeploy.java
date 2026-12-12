package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 发布部署明细：发布时每条部署的快照与执行结果
 */
@Data
@TableName("dev_release_deploy")
@EqualsAndHashCode(callSuper = true)
public class ReleaseDeploy extends BaseEntity {

    @TableId
    private Long id;

    private Long releaseId;

    /**
     * 部署配置id，配置已删除时为空
     */
    private Long deployId;

    /**
     * 部署名称快照
     */
    private String deployName;

    private String host;

    private Integer port;

    private String username;

    /**
     * 凭据的 AES-GCM 密文快照
     */
    private String credentialCipher;

    /**
     * 部署参数快照 JSON
     */
    private String deployParams;

    /**
     * 脚本来源快照，见 ScriptModeEnum
     */
    private Integer scriptMode;

    private String scriptPath;

    private String scriptCipher;

    private String scriptShell;

    private Integer continueOnError;

    /**
     * 执行状态，见 StageStatusEnum
     */
    private Integer status;

    private Integer exitCode;

    private String logSegment;

    /**
     * 目标状态快照 JSON
     */
    private String targetState;

    private String errorMsg;

    private Date startedAt;

    private Date finishedAt;

    /**
     * 耗时（秒）
     */
    @TableField("duration_seconds")
    private Integer duration;
}
