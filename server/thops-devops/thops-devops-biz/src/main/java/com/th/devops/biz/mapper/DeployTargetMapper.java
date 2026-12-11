package com.th.devops.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.th.devops.api.entity.DeployTarget;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DeployTargetMapper extends BaseMapper<DeployTarget> {
}
