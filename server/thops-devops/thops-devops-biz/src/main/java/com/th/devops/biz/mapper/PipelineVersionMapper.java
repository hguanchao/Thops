package com.th.devops.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.th.devops.api.entity.PipelineVersion;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PipelineVersionMapper extends BaseMapper<PipelineVersion> {
}
