package com.th.devops.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.th.devops.api.entity.RunStage;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RunStageMapper extends BaseMapper<RunStage> {

    /**
     * 物理删除运行关联数据，供保留策略使用
     *
     * @param runId 运行id
     * @return 删除行数
     */
    @Delete("DELETE FROM dev_run_stage WHERE run_id = #{runId}")
    int purgeByRunId(@Param("runId") Long runId);
}
