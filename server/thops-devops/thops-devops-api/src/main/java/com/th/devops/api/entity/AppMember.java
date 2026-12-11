package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 应用成员
 */
@Data
@TableName("dev_app_member")
@EqualsAndHashCode(callSuper = true)
public class AppMember extends BaseEntity {

    @TableId
    private Long id;

    private Long appId;

    private Long userId;

    /**
     * 角色 OWNER/DEV/RELEASE
     */
    private String role;
}
