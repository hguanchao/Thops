package com.th.devops.api.vo;

import com.th.devops.api.dto.env.ApproverConfig;
import com.th.devops.api.dto.env.GateThreshold;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 环境视图
 */
@Data
@Schema(description = "环境")
public class EnvVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "应用id")
    private Long appId;

    @Schema(description = "编码")
    private String code;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "类型")
    private Integer type;

    @Schema(description = "部署方式")
    private Integer deployType;

    @Schema(description = "是否需要审批")
    private Integer requireApproval;

    @Schema(description = "发布窗口")
    private String releaseWindow;

    @Schema(description = "审批流配置")
    private List<ApproverConfig> approvers;

    @Schema(description = "发布门禁配置")
    private List<GateThreshold> gates;

    @Schema(description = "冒烟测试地址")
    private String smokeUrl;

    @Schema(description = "冒烟期望的 HTTP 状态码")
    private Integer smokeExpectStatus;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "创建时间")
    private Date createTime;
}
