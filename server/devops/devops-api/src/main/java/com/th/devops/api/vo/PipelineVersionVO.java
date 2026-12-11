package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 流水线版本
 */
@Data
@Schema(description = "流水线版本")
public class PipelineVersionVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "版本号")
    private Integer version;

    @Schema(description = "是否锁定")
    private Integer locked;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    private Date createTime;
}
