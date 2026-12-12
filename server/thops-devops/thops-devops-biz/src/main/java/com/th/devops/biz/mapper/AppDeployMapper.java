package com.th.devops.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.th.devops.api.entity.AppDeploy;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AppDeployMapper extends BaseMapper<AppDeploy> {
}
