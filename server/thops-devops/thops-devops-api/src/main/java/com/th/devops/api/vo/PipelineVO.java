package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 流水线视图
 */
@Data
@Schema(description = "流水线")
public class PipelineVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "应用编码")
    private String appCode;

    @Schema(description = "应用名称")
    private String appName;

    @Schema(description = "编码")
    private String code;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "当前版本")
    private Integer currentVersion;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "是否主流水线")
    private Boolean main;

    @Schema(description = "创建时间")
    private Date createTime;
}
