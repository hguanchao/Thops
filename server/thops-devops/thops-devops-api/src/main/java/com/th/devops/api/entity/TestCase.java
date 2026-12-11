package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 测试用例
 */
@Data
@TableName("dev_test_case")
@EqualsAndHashCode(callSuper = true)
public class TestCase extends BaseEntity {

    @TableId
    private Long id;

    private Long appId;

    private String code;

    private String name;

    private Integer type;

    private Integer priority;

    private String preCondition;

    private String steps;

    private String expected;

    private Integer status;
}
