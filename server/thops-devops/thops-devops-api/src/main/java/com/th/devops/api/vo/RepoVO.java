package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 代码源视图
 */
@Data
@Schema(description = "代码源")
public class RepoVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "类型")
    private Integer type;

    @Schema(description = "服务地址")
    private String url;

    @Schema(description = "Token掩码，仅显示末4位")
    private String tokenMask;

    @Schema(description = "默认分支")
    private String defaultBranch;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    private Date createTime;
}
