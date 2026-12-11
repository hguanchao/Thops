package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * AI 归因统计
 */
@Data
@Schema(description = "AI归因统计")
public class AiStatVO {

    @Schema(description = "归因总数")
    private Long total;

    @Schema(description = "有用数")
    private Long useful;

    @Schema(description = "无用数")
    private Long useless;

    @Schema(description = "采纳率")
    private Double adoptionRate;

    @Schema(description = "分类分布")
    private Map<Integer, Long> categories;
}
