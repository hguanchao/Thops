package com.th.system.api.dto.query;

import com.th.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class UserQuery extends Query {

    @Schema(description = "租户编码")
    private String tenantId;

    @Schema(description = "用户id集合，按id批量查询时使用")
    private List<Long> ids;

    @Schema(description = "关键字，同时匹配昵称与账号")
    private String keyword;

    @Schema(description = "用户账号")
    private String account;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "账号状态 0=禁用 1=正常")
    private Integer status;

    @Schema(description = "部门id")
    private String deptId;
}