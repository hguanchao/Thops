package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 测试执行记录
 */
@Data
@TableName("dev_test_execution")
@EqualsAndHashCode(callSuper = true)
public class TestExecution extends BaseEntity {

    @TableId
    private Long id;

    private Long caseId;

    private Long runId;

    private Integer result;

    private String actual;

    private Long executor;

    private Date executedAt;

    private Integer duration;
}
