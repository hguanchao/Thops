package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 代码源
 */
@Data
@TableName("dev_repo")
@EqualsAndHashCode(callSuper = true)
public class Repo extends BaseEntity {

    @TableId
    private Long id;

    private String name;

    /**
     * 类型，见 RepoTypeEnum
     */
    private Integer type;

    private String url;

    /**
     * AccessToken AES-GCM 密文
     */
    private String tokenCipher;

    private String defaultBranch;

    private String remark;
}
