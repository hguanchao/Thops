package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 审批
 */
@Data
@TableName("dev_approval")
@EqualsAndHashCode(callSuper = true)
public class Approval extends BaseEntity {

    @TableId
    private Long id;

    private Long releaseId;

    private Long runId;

    /**
     * 运行审批对应的阶段标识
     */
    private String stageKey;

    /**
     * 审批所属环境id
     */
    private Long envId;

    /**
     * 类型，见 ApprovalTypeEnum
     */
    private Integer type;

    /**
     * 状态，见 ApprovalStatusEnum
     */
    private Integer status;

    /**
     * 当前审批级别，从 1 开始
     */
    private Integer level;

    private Integer totalLevel;

    private Long approverId;

    /**
     * 审批人快照 JSON
     */
    private String approverConfig;

    /**
     * 处理渠道，见 ApprovalChannelEnum
     */
    private Integer channel;

    private String comment;

    private Long handleUser;

    private Date handleTime;

    private Date expireAt;

    /**
     * 乐观锁版本号
     */
    private Integer version;

    /**
     * 豁免原因
     */
    private String reason;

    /**
     * 豁免指标（EXEMPT 审批使用）
     */
    private Integer metric;
}
