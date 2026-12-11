package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 制品详情
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "制品详情")
public class ArtifactDetailVO extends ArtifactVO {

    @Schema(description = "来源运行")
    private RunVO sourceRun;

    @Schema(description = "使用过该制品的发布")
    private List<ReleaseVO> releases;
}
