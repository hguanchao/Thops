package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 发布追溯链
 */
@Data
@Schema(description = "发布追溯链")
public class TraceVO {

    @Schema(description = "发布单")
    private ReleaseVO release;

    @Schema(description = "制品")
    private ArtifactVO artifact;

    @Schema(description = "来源运行")
    private RunVO run;

    @Schema(description = "触发人")
    private String triggerAccount;

    @Schema(description = "commit")
    private String commitSha;

    @Schema(description = "审批记录")
    private List<ApprovalVO> approvals;
}
