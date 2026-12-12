package com.th.devops.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.th.devops.api.entity.KbChunk;
import com.th.devops.biz.insight.KbSearchRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 知识库切块 Mapper
 */
@Mapper
public interface KbChunkMapper extends BaseMapper<KbChunk> {

    /**
     * 全文检索切块（按相关度排序）
     */
    List<KbSearchRow> search(@Param("query") String query,
                             @Param("category") String category,
                             @Param("topK") int topK);

    /**
     * 按切块id批量回查原文（向量命中后还原内容），只取启用且分类匹配的文档
     */
    List<KbSearchRow> searchByIds(@Param("chunkIds") List<Long> chunkIds,
                                  @Param("category") String category);
}
