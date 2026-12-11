package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 制品视图
 */
@Data
@Schema(description = "制品")
public class ArtifactVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "应用编码")
    private String appCode;

    @Schema(description = "应用名称")
    private String appName;

    @Schema(description = "来源运行id")
    private Long runId;

    @Schema(description = "镜像仓库")
    private String registry;

    @Schema(description = "镜像名")
    private String image;

    @Schema(description = "tag")
    private String tag;

    @Schema(description = "digest")
    private String digest;

    @Schema(description = "大小(字节)")
    private Long size;

    @Schema(description = "commit")
    private String commitSha;

    @Schema(description = "分支")
    private String branch;

    @Schema(description = "是否晋级")
    private Integer promoted;

    @Schema(description = "创建时间")
    private Date createTime;
}
