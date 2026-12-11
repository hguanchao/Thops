package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.jdbc.provider.Page;
import com.th.devops.api.dto.KbAskDTO;
import com.th.devops.api.dto.KbDocumentDTO;
import com.th.devops.api.dto.query.KbDocumentQuery;
import com.th.devops.api.entity.KbChunk;
import com.th.devops.api.entity.KbDocument;
import com.th.devops.api.vo.KbAnswerVO;
import com.th.devops.api.vo.KbDocumentVO;
import com.th.devops.api.vo.KbHitVO;
import com.th.devops.biz.ai.AiGateway;
import com.th.devops.biz.insight.KbSearchRow;
import com.th.devops.biz.insight.KbSplitter;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.KbChunkMapper;
import com.th.devops.biz.mapper.KbDocumentMapper;
import com.th.devops.biz.service.IKbService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 知识库服务实现：文档切块入库 + 全文检索 + AI 生成/兜底
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KbServiceImpl extends ServiceImpl<KbDocumentMapper, KbDocument> implements IKbService {

    private static final int MAX_HITS = 5;

    private final KbChunkMapper chunkMapper;
    private final AiGateway aiGateway;
    private final AuditService auditService;

    @Override
    public IPage<KbDocumentVO> pageList(KbDocumentQuery body) {
        var wrapper = Wrappers.<KbDocument>lambdaQuery()
                .like(StrUtil.isNotBlank(body.getKeyword()), KbDocument::getTitle, body.getKeyword())
                .eq(StrUtil.isNotBlank(body.getCategory()), KbDocument::getCategory, body.getCategory())
                .orderByDesc(KbDocument::getCreateTime);
        IPage<KbDocument> page = page(Page.create(body), wrapper);
        IPage<KbDocumentVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        Map<Long, Integer> counts = chunkCount(page.getRecords());
        result.setRecords(page.getRecords().stream().map(doc -> toVO(doc, counts)).toList());
        return result;
    }

    @Override
    public List<KbDocumentVO> listAll() {
        List<KbDocument> docs = list(Wrappers.<KbDocument>lambdaQuery()
                .eq(KbDocument::getEnabled, 1).orderByDesc(KbDocument::getCreateTime));
        Map<Long, Integer> counts = chunkCount(docs);
        return docs.stream().map(doc -> toVO(doc, counts)).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(KbDocumentDTO body) {
        KbDocument existing = ObjUtil.isEmpty(body.getId()) ? null : getById(body.getId());
        if (ObjUtil.isNotEmpty(body.getId()) && existing == null) {
            throw new ServiceException("文档不存在");
        }
        KbDocument document = BeanUtil.copy(body, KbDocument.class);
        document.setEnabled(body.getEnabled() == null ? 1 : body.getEnabled());
        boolean success = saveOrUpdate(document);
        if (success) {
            // 重新切块入库
            chunkMapper.delete(Wrappers.<KbChunk>lambdaQuery().eq(KbChunk::getDocumentId, document.getId()));
            List<String> chunks = KbSplitter.split(body.getContent(), KbSplitter.DEFAULT_CHUNK_SIZE);
            for (int i = 0; i < chunks.size(); i++) {
                KbChunk chunk = new KbChunk();
                chunk.setDocumentId(document.getId());
                chunk.setChunkIndex(i);
                chunk.setContent(chunks.get(i));
                chunk.setCreateTime(new Date());
                chunkMapper.insert(chunk);
            }
            auditService.record("save", "kbDocument", document.getId(), existing, document);
        }
        return success;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的文档");
        }
        List<KbDocument> docs = listByIds(ids);
        boolean removed = removeByIds(ids);
        if (removed) {
            chunkMapper.delete(Wrappers.<KbChunk>lambdaQuery().in(KbChunk::getDocumentId, ids));
            for (KbDocument doc : docs) {
                auditService.record("deleted", "kbDocument", doc.getId(), doc, null);
            }
        }
        return removed;
    }

    @Override
    public KbAnswerVO ask(KbAskDTO body) {
        int topK = body.getTopK() == null || body.getTopK() <= 0 ? MAX_HITS : Math.min(body.getTopK(), 20);
        List<KbSearchRow> rows = chunkMapper.search(body.getQuestion(), body.getCategory(), topK);
        List<KbHitVO> hits = rows.stream().map(row -> {
            KbHitVO hit = new KbHitVO();
            hit.setDocumentId(row.getDocumentId());
            hit.setTitle(row.getTitle());
            hit.setChunkIndex(row.getChunkIndex());
            hit.setContent(row.getContent());
            hit.setRank(row.getRank());
            return hit;
        }).toList();
        KbAnswerVO vo = new KbAnswerVO();
        vo.setHits(hits);
        vo.setDocumentIds(hits.stream().map(KbHitVO::getDocumentId).distinct().toList());
        if (hits.isEmpty()) {
            vo.setSource(2);
            vo.setAnswer("知识库中未检索到相关内容，请调整问题或补充文档。");
            return vo;
        }
        String context = hits.stream()
                .map(hit -> "【" + hit.getTitle() + "·块" + hit.getChunkIndex() + "】\n" + hit.getContent())
                .collect(Collectors.joining("\n\n"));
        String prompt = "请仅依据以下知识库片段回答问题，不要编造片段之外的内容。\n\n"
                + context + "\n\n问题：" + body.getQuestion();
        try {
            String answer = aiGateway.chat(prompt);
            if (StrUtil.isNotBlank(answer)) {
                vo.setSource(1);
                vo.setAnswer(answer);
                return vo;
            }
        } catch (Exception e) {
            log.warn("RAG AI answer failed, fallback to retrieved chunks", e);
        }
        vo.setSource(2);
        StringBuilder fallback = new StringBuilder("AI 不可用，以下为检索到的相关内容：\n\n");
        for (KbHitVO hit : hits) {
            fallback.append("【").append(hit.getTitle()).append("·块").append(hit.getChunkIndex())
                    .append("】\n").append(hit.getContent()).append("\n\n");
        }
        vo.setAnswer(fallback.toString().trim());
        return vo;
    }

    private Map<Long, Integer> chunkCount(List<KbDocument> docs) {
        if (CollUtil.isEmpty(docs)) {
            return Map.of();
        }
        List<Object> counts = chunkMapper.selectObjs(Wrappers.<KbChunk>lambdaQuery()
                .select(KbChunk::getDocumentId)
                .in(KbChunk::getDocumentId, docs.stream().map(KbDocument::getId).toList()));
        Map<Long, Integer> result = new java.util.HashMap<>();
        for (Object id : counts) {
            Long documentId = Long.valueOf(String.valueOf(id));
            result.merge(documentId, 1, Integer::sum);
        }
        return result;
    }

    private KbDocumentVO toVO(KbDocument doc, Map<Long, Integer> counts) {
        KbDocumentVO vo = BeanUtil.copy(doc, KbDocumentVO.class);
        vo.setChunkCount(counts.getOrDefault(doc.getId(), 0));
        return vo;
    }
}
