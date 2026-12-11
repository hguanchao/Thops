package com.th.devops.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.th.devops.api.entity.EnvVariable;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface EnvVariableMapper extends BaseMapper<EnvVariable> {
}
