package com.th.devops.api.dto.pipeline;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 画布坐标
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "画布坐标")
public class Position {

    @Schema(description = "x")
    private double x;

    @Schema(description = "y")
    private double y;
}
