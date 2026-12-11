package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 发布单操作（取消/回滚）
 */
@Data
@Schema(description = "发布单操作")
public class ReleaseActionDTO {

    @Schema(description = "备注")
    private String comment;
}
