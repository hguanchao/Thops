package com.th.devops.api.dto;

import com.th.devops.api.dto.env.ApproverConfig;
import com.th.devops.api.dto.env.GateThreshold;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 环境保存
 */
@Data
@Schema(description = "环境")
public class EnvDTO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "环境编码")
    @NotBlank(message = "环境编码不能为空")
    private String code;

    @Schema(description = "环境名称")
    @NotBlank(message = "环境名称不能为空")
    private String name;

    @Schema(description = "类型 1=DEV 2=STAGING 3=PROD")
    @NotNull(message = "环境类型不能为空")
    private Integer type;

    @Schema(description = "是否需要审批 0=否 1=是")
    private Integer requireApproval;

    @Schema(description = "发布窗口 HH:mm-HH:mm")
    private String releaseWindow;

    @Valid
    @Schema(description = "审批流配置")
    private List<ApproverConfig> approvers;

    @Valid
    @Schema(description = "发布门禁配置")
    private List<GateThreshold> gates;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "状态")
    private Integer status;
}
