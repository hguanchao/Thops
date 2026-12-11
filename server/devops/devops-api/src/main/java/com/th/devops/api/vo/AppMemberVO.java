package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 应用成员视图
 */
@Data
@Schema(description = "应用成员")
public class AppMemberVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "用户id")
    private Long userId;

    @Schema(description = "角色 OWNER/DEV/RELEASE")
    private String role;
}
