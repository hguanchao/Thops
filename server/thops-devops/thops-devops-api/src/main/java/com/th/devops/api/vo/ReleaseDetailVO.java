package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 发布详情
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "发布详情")
public class ReleaseDetailVO extends ReleaseVO {

    @Schema(description = "部署明细")
    private List<ReleaseDeployVO> deploys;

    @Schema(description = "阶段时间线")
    private List<ReleaseStageVO> stages;

    @Schema(description = "审批记录")
    private List<ApprovalVO> approvals;

    @Schema(description = "发布门禁结果")
    private List<GateResultVO> gates;

    @Schema(description = "制品信息")
    private ArtifactVO artifact;

    @Schema(description = "由该发布回滚产生的发布id")
    private Long rollbackTo;
}
