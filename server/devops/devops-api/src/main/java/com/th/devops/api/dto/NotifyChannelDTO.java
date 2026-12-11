package com.th.devops.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 通知渠道保存
 */
@Data
@Schema(description = "通知渠道")
public class NotifyChannelDTO {

    @Schema(description = "id")
    private Long id;

    @Schema(description = "名称")
    @NotBlank(message = "名称不能为空")
    private String name;

    @Schema(description = "类型 1=企微 2=钉钉")
    @NotNull(message = "渠道类型不能为空")
    private Integer type;

    @Schema(description = "webhook地址，编辑时留空表示不修改")
    private String webhook;

    @Schema(description = "签名密钥，编辑时留空表示不修改")
    private String secret;

    @Schema(description = "订阅事件编码")
    private List<Integer> events;

    @Schema(description = "是否启用")
    private Integer enabled;

    @Schema(description = "备注")
    private String remark;
}
