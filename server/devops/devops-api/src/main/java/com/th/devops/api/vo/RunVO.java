package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 运行视图
 */
@Data
@Schema(description = "运行")
public class RunVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "应用编码")
    private String appCode;

    @Schema(description = "应用名称")
    private String appName;

    @Schema(description = "流水线id")
    private Long pipelineId;

    @Schema(description = "流水线编码")
    private String pipelineCode;

    @Schema(description = "流水线名称")
    private String pipelineName;

    @Schema(description = "流水线版本")
    private Integer version;

    @Schema(description = "触发方式")
    private Integer triggerType;

    @Schema(description = "触发人")
    private String triggerAccount;

    @Schema(description = "提交SHA")
    private String commitSha;

    @Schema(description = "提交信息")
    private String commitMessage;

    @Schema(description = "分支")
    private String branch;

    @Schema(description = "环境id")
    private Long envId;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "buildNo")
    private Integer buildNo;

    @Schema(description = "排队时间")
    private Date queuedAt;

    @Schema(description = "开始时间")
    private Date startedAt;

    @Schema(description = "结束时间")
    private Date finishedAt;

    @Schema(description = "耗时秒")
    private Integer duration;

    @Schema(description = "错误信息")
    private String errorMsg;

    @Schema(description = "创建时间")
    private Date createTime;
}
