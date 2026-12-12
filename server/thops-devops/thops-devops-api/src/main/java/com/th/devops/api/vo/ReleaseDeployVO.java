package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 发布部署明细视图
 */
@Data
@Schema(description = "发布部署明细")
public class ReleaseDeployVO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "部署配置id")
    private Long deployId;

    @Schema(description = "部署名称")
    private String deployName;

    @Schema(description = "主机地址")
    private String host;

    @Schema(description = "端口")
    private Integer port;

    @Schema(description = "登录用户名")
    private String username;

    @Schema(description = "部署参数")
    private String deployParams;

    @Schema(description = "脚本来源 1=远程路径 2=手动脚本 3=流水线任务脚本")
    private Integer scriptMode;

    @Schema(description = "远程脚本路径")
    private String scriptPath;

    @Schema(description = "执行状态")
    private Integer status;

    @Schema(description = "退出码")
    private Integer exitCode;

    @Schema(description = "错误信息")
    private String errorMsg;

    @Schema(description = "开始时间")
    private Date startedAt;

    @Schema(description = "结束时间")
    private Date finishedAt;

    @Schema(description = "耗时秒")
    private Integer duration;

    @Schema(description = "日志")
    private String logSegment;
}
