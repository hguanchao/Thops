package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 事件 outbox
 */
@Data
@TableName("dev_outbox")
@EqualsAndHashCode(callSuper = true)
public class Outbox extends BaseEntity {

    @TableId
    private Long id;

    private String eventType;

    /**
     * 事件载荷 JSON
     */
    private String payload;

    private Date sentAt;

    private Integer retry;

    private Date nextRetryAt;

    private String errorMsg;
}
