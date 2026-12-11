package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 提交记录
 */
@Data
@Schema(description = "提交记录")
public class CommitVO {

    @Schema(description = "提交SHA")
    private String sha;

    @Schema(description = "作者")
    private String author;

    @Schema(description = "提交时间")
    private String date;

    @Schema(description = "提交信息")
    private String message;
}
