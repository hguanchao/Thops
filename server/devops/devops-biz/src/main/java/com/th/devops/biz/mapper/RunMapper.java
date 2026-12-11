package com.th.devops.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.th.devops.api.entity.Run;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RunMapper extends BaseMapper<Run> {

    /**
     * 物理删除运行，供保留策略使用
     *
     * @param id 运行id
     * @return 删除行数
     */
    @Delete("DELETE FROM dev_run WHERE id = #{id}")
    int purgeById(@Param("id") Long id);
}
