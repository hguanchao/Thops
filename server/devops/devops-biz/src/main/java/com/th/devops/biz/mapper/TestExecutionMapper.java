package com.th.devops.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.th.devops.api.entity.TestExecution;
import org.apache.ibatis.annotations.Mapper;

/**
 * 测试执行 Mapper
 */
@Mapper
public interface TestExecutionMapper extends BaseMapper<TestExecution> {
}
