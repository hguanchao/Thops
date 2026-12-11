package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 版本对比
 */
@Data
@Schema(description = "流水线版本对比")
public class VersionCompareVO {

    @Schema(description = "左侧版本")
    private PipelineVersionVO left;

    @Schema(description = "右侧版本")
    private PipelineVersionVO right;

    @Schema(description = "差异行")
    private List<String> diff;
}
