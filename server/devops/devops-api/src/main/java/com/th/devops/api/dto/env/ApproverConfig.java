package com.th.devops.api.dto.env;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 审批流配置项
 */
@Data
@Schema(description = "审批流配置")
public class ApproverConfig {

    @Schema(description = "类型 USER/ROLE")
    private String type;

    @Schema(description = "用户或角色id")
    private List<Long> ids;
}
