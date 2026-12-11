package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 操作审计，只追加
 */
@Data
@TableName("dev_audit_log")
@EqualsAndHashCode(callSuper = true)
public class AuditLog extends BaseEntity {

    @TableId
    private Long id;

    private Long userId;

    private String userAccount;

    private String action;

    private String target;

    private String targetId;

    private String beforeValue;

    private String afterValue;

    private String ip;
}
