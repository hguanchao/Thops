package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 项目视图
 */
@Data
@Schema(description = "项目")
public class ProjectVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "编码")
    private String code;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "并发配额")
    private Integer maxConcurrency;

    @Schema(description = "制品大小上限(MB)")
    private Integer maxArtifactMb;

    @Schema(description = "创建时间")
    private Date createTime;
}
