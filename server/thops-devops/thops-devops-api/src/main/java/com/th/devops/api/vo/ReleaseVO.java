package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 发布单视图
 */
@Data
@Schema(description = "发布单")
public class ReleaseVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "应用编码")
    private String appCode;

    @Schema(description = "应用名称")
    private String appName;

    @Schema(description = "环境id")
    private Long envId;

    @Schema(description = "环境编码")
    private String envCode;

    @Schema(description = "环境名称")
    private String envName;

    @Schema(description = "制品id")
    private Long artifactId;

    @Schema(description = "制品tag")
    private String artifactTag;

    @Schema(description = "类型")
    private Integer type;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "策略")
    private Integer strategy;

    @Schema(description = "部署方式快照 1=SSH 2=Docker 3=K8s")
    private Integer deployType;

    @Schema(description = "变更说明")
    private String changeDesc;

    @Schema(description = "操作人")
    private Long operator;

    @Schema(description = "回滚来源")
    private Long rollbackFrom;

    @Schema(description = "开始时间")
    private Date startedAt;

    @Schema(description = "结束时间")
    private Date finishedAt;

    @Schema(description = "耗时秒")
    private Integer duration;

    @Schema(description = "错误信息")
    private String errorMsg;

    @Schema(description = "创建时间")
    private Date createTime;
}
