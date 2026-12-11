package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 环境变量视图，敏感值掩码
 */
@Data
@Schema(description = "环境变量")
public class EnvVariableVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "环境id")
    private Long envId;

    @Schema(description = "变量组编码")
    private String groupCode;

    @Schema(description = "变量名")
    private String key;

    @Schema(description = "变量值，敏感时为 ******")
    private String value;

    @Schema(description = "是否敏感")
    private Integer secret;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    private Date createTime;
}
