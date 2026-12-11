package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 审批视图
 */
@Data
@Schema(description = "审批")
public class ApprovalVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "发布id")
    private Long releaseId;

    @Schema(description = "运行id")
    private Long runId;

    @Schema(description = "类型")
    private Integer type;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "当前级别")
    private Integer level;

    @Schema(description = "总级别")
    private Integer totalLevel;

    @Schema(description = "审批人")
    private Long approverId;

    @Schema(description = "处理渠道")
    private Integer channel;

    @Schema(description = "处理意见")
    private String comment;

    @Schema(description = "处理人")
    private Long handleUser;

    @Schema(description = "处理时间")
    private Date handleTime;

    @Schema(description = "过期时间")
    private Date expireAt;

    @Schema(description = "豁免原因")
    private String reason;

    @Schema(description = "创建时间")
    private Date createTime;
}
