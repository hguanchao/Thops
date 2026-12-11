package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 部署目标
 */
@Data
@TableName("dev_deploy_target")
@EqualsAndHashCode(callSuper = true)
public class DeployTarget extends BaseEntity {

    @TableId
    private Long id;

    private Long envId;

    private String name;

    /**
     * 类型，见 TargetTypeEnum
     */
    private Integer type;

    /**
     * 配置 JSON 的 AES-GCM 密文
     */
    private String configCipher;

    private String remark;

    private Integer status;
}
