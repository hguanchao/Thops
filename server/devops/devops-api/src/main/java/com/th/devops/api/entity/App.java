package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 应用
 */
@Data
@TableName("dev_app")
@EqualsAndHashCode(callSuper = true)
public class App extends BaseEntity {

    @TableId
    private Long id;

    private Long projectId;

    /**
     * 应用编码，全局唯一且不可变
     */
    private String code;

    private String name;

    private Long repoId;

    private String defaultBranch;

    /**
     * 构建类型，见 BuildTypeEnum
     */
    private Integer buildType;

    private Long ownerId;

    private String description;

    /**
     * 状态，见 AppStatusEnum
     */
    private Integer status;

    private Long mainPipelineId;

    /**
     * webhook 密钥 AES-GCM 密文
     */
    private String webhookCipher;
}
