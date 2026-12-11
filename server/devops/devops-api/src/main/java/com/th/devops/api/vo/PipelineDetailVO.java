package com.th.devops.api.vo;

import com.th.devops.api.dto.pipeline.PipelineDefinition;
import com.th.devops.api.dto.pipeline.TriggerRule;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 流水线详情
 */
@Data
@Schema(description = "流水线详情")
public class PipelineDetailVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "应用id")
    private Long appId;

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

    @Schema(description = "触发规则")
    private List<TriggerRule> triggers;

    @Schema(description = "编排DSL")
    private PipelineDefinition definition;

    @Schema(description = "当前版本是否锁定")
    private Boolean locked;

    @Schema(description = "创建时间")
    private Date createTime;
}
