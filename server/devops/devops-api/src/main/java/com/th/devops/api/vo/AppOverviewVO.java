package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 应用运行态概览
 */
@Data
@Schema(description = "应用运行态概览")
public class AppOverviewVO {

    @Schema(description = "最近10次运行")
    private List<RunVO> recentRuns;

    @Schema(description = "最近成功制品")
    private ArtifactVO lastArtifact;

    @Schema(description = "最近一次发布")
    private ReleaseVO lastRelease;

    @Schema(description = "各环境状态")
    private List<AppEnvStatusVO> envStatuses;
}
