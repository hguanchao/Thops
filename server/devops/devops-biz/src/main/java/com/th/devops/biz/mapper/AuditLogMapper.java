package com.th.devops.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.th.devops.api.entity.AuditLog;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;

@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {

    /**
     * 物理删除过期审计
     *
     * @param cutoff 截止时间
     * @return 删除行数
     */
    @Delete("DELETE FROM dev_audit_log WHERE create_time < #{cutoff}")
    int purgeBefore(@Param("cutoff") Date cutoff);
}
