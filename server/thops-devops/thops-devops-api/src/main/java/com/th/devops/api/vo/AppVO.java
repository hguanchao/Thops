package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 应用视图
 */
@Data
@Schema(description = "应用")
public class AppVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "项目id")
    private Long projectId;

    @Schema(description = "项目名称")
    private String projectName;

    @Schema(description = "编码")
    private String code;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "代码源id")
    private Long repoId;

    @Schema(description = "代码源名称")
    private String repoName;

    @Schema(description = "默认分支")
    private String defaultBranch;

    @Schema(description = "构建类型")
    private Integer buildType;

    @Schema(description = "负责人id")
    private Long ownerId;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "主流水线id")
    private Long mainPipelineId;

    @Schema(description = "是否已生成webhook密钥")
    private Boolean webhookConfigured;

    @Schema(description = "创建时间")
    private Date createTime;
}
