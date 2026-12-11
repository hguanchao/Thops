package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 制品登记回调
 */
@Data
@Schema(description = "制品登记")
public class ArtifactCallbackDTO {

    @Schema(description = "运行id")
    private Long runId;

    @Schema(description = "镜像仓库")
    private String registry;

    @Schema(description = "镜像名")
    private String image;

    @Schema(description = "tag")
    private String tag;

    @Schema(description = "digest，必填")
    private String digest;

    @Schema(description = "大小(字节)")
    private Long size;

    @Schema(description = "commit")
    private String commitSha;

    @Schema(description = "分支")
    private String branch;
}
