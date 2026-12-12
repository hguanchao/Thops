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
import com.th.devops.biz.insight.KbFusion;
import com.th.devops.biz.insight.KbSearchRow;
import com.th.devops.biz.insight.KbSplitter;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.KbChunkMapper;
import com.th.devops.biz.mapper.KbDocumentMapper;
import com.th.devops.biz.service.IKbService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 知识库服务实现：文档切块入库 + 向量/全文混合检索 + AI 生成/兜底。
 *
 * <p>向量由 Spring AI 的 EmbeddingModel 自动生成并存入 PgVectorStore，
 * 主键即切块 id：向量库负责语义召回，PG 全文索引负责精确召回，
 * 两路结果用 RRF 融合后交给 AI 生成答案。
 * 外部依赖（embedding 服务 / 向量库 / AI）不可用时降级，不阻断主流程。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KbServiceImpl extends ServiceImpl<KbDocumentMapper, KbDocument> implements IKbService {

    /** 默认最多召回片段数 */
    private static final int MAX_HITS = 5;

    private final KbChunkMapper chunkMapper;
    private final AiGateway aiGateway;
    private final AuditService auditService;
    private final VectorStore vectorStore;
    private final TransactionTemplate transactionTemplate;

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
    public boolean save(KbDocumentDTO body) {
        KbDocument existing = ObjUtil.isEmpty(body.getId()) ? null : getById(body.getId());
        if (ObjUtil.isNotEmpty(body.getId()) && existing == null) {
            throw new ServiceException("文档不存在");
        }
        KbDocument document = BeanUtil.copy(body, KbDocument.class);
        document.setEnabled(body.getEnabled() == null ? 1 : body.getEnabled());
        Indexed saved = transactionTemplate.execute(status -> persist(existing, document,
                KbSplitter.split(body.getContent(), KbSplitter.DEFAULT_CHUNK_SIZE)));
        if (saved == null) {
            return false;
        }
        indexVectors(saved);
        return true;
    }

    /**
     * 保存文档并重建切块（同一事务）。向量写入是外部调用，放在事务提交之后，失败不影响文档主数据。
     *
     * @return 待更新的向量，文档保存失败时返回 null
     */
    private Indexed persist(KbDocument existing, KbDocument document, List<String> chunks) {
        if (!saveOrUpdate(document)) {
            return null;
        }
        // 切块每次重建都拿到新 id，先记下旧 id，提交后据此清理旧向量
        Indexed saved = new Indexed(document.getId(), chunkIdsOf(List.of(document.getId())), new ArrayList<>());
        chunkMapper.delete(Wrappers.<KbChunk>lambdaQuery().eq(KbChunk::getDocumentId, document.getId()));
        for (int i = 0; i < chunks.size(); i++) {
            KbChunk chunk = new KbChunk();
            chunk.setDocumentId(document.getId());
            chunk.setChunkIndex(i);
            chunk.setContent(chunks.get(i));
            chunk.setCreateTime(new Date());
            chunkMapper.insert(chunk);
            // 向量以切块 id 为主键
            saved.documents().add(Document.builder()
                    .id(String.valueOf(chunk.getId()))
                    .text(chunks.get(i))
                    .build());
        }
        auditService.record("save", "kbDocument", document.getId(), existing, document);
        return saved;
    }

    @Override
    public boolean delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的文档");
        }
        List<String> chunkIds = transactionTemplate.execute(status -> {
            List<KbDocument> docs = listByIds(ids);
            if (!removeByIds(ids)) {
                return null;
            }
            List<String> removed = chunkIdsOf(ids);
            chunkMapper.delete(Wrappers.<KbChunk>lambdaQuery().in(KbChunk::getDocumentId, ids));
            for (KbDocument doc : docs) {
                auditService.record("deleted", "kbDocument", doc.getId(), doc, null);
            }
            return removed;
        });
        if (chunkIds == null) {
            return false;
        }
        // 向量清理放在事务提交之后，失败只记日志，不影响删除结果
        deleteVectors(chunkIds);
        return true;
    }

    /**
     * 取文档下全部切块 id（即向量主键）
     */
    private List<String> chunkIdsOf(List<Long> documentIds) {
        List<Object> ids = chunkMapper.selectObjs(Wrappers.<KbChunk>lambdaQuery()
                .select(KbChunk::getId).in(KbChunk::getDocumentId, documentIds));
        return ids.stream().map(String::valueOf).toList();
    }

    @Override
    public KbAnswerVO ask(KbAskDTO body) {
        int topK = body.getTopK() == null || body.getTopK() <= 0 ? MAX_HITS : Math.min(body.getTopK(), 20);
        // 两路召回：向量（语义）+ 全文（精确），向量不可用时退化为纯全文
        List<KbFusion.Candidate> vectorHits = vectorSearch(body.getQuestion(), body.getCategory(), topK);
        List<KbFusion.Candidate> keywordHits = toCandidates(
                chunkMapper.search(body.getQuestion(), body.getCategory(), topK));
        List<KbHitVO> hits = KbFusion.fuse(vectorHits, keywordHits, topK).stream().map(candidate -> {
            KbHitVO hit = new KbHitVO();
            hit.setDocumentId(candidate.getDocumentId());
            hit.setTitle(candidate.getTitle());
            hit.setChunkIndex(candidate.getChunkIndex());
            hit.setContent(candidate.getContent());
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
        // 防幻觉：强制只引用给定片段、无依据时明确拒答，并要求引用块编号便于溯源核对。
        String prompt = "你是知识库问答助手。规则：\n"
                + "1. 只能依据下面的知识库片段回答，禁止使用片段之外的知识或推断。\n"
                + "2. 若片段不足以回答问题，直接回答「知识库中没有相关信息」，不要猜测。\n"
                + "3. 回答末尾用「来源：文档名·块序号」列出实际引用的片段。\n\n"
                + "知识库片段：\n" + context + "\n\n问题：" + body.getQuestion();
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

    /**
     * 向量检索：按语义相似度召回。embedding 服务或向量库不可用时返回空列表，由全文检索兜底。
     */
    private List<KbFusion.Candidate> vectorSearch(String question, String category, int topK) {
        try {
            List<Document> documents = vectorStore.similaritySearch(
                    SearchRequest.builder().query(question).topK(topK).build());
            if (documents.isEmpty()) {
                return List.of();
            }
            // 向量主键即切块 id，回查 chunk 表拿原文与文档标题（只保留启用且分类匹配的文档）
            List<Long> chunkIds = documents.stream().map(document -> Long.valueOf(document.getId())).toList();
            Map<Long, KbSearchRow> rows = chunkMapper.searchByIds(chunkIds, category).stream()
                    .collect(Collectors.toMap(KbSearchRow::getChunkId, row -> row));
            return toCandidates(chunkIds.stream().filter(rows::containsKey).map(rows::get).toList());
        } catch (Exception e) {
            log.warn("Vector search failed, fallback to keyword only. question={}", question, e);
            return List.of();
        }
    }

    private List<KbFusion.Candidate> toCandidates(List<KbSearchRow> rows) {
        return rows.stream()
                .map(row -> new KbFusion.Candidate(row.getChunkId(), row.getDocumentId(),
                        row.getChunkIndex(), row.getContent(), row.getTitle()))
                .toList();
    }

    /**
     * 写入向量库：embedding 由 Spring AI 自动生成。先清理旧向量再写新向量，失败只记日志。
     */
    private void indexVectors(Indexed saved) {
        try {
            if (!saved.oldChunkIds().isEmpty()) {
                vectorStore.delete(saved.oldChunkIds());
            }
            vectorStore.add(saved.documents());
        } catch (Exception e) {
            log.warn("Index vectors failed, document will be keyword-search only. documentId={}", saved.documentId(), e);
        }
    }

    /**
     * 删除向量库中的切块向量，失败只记日志。
     */
    private void deleteVectors(List<String> chunkIds) {
        if (chunkIds.isEmpty()) {
            return;
        }
        try {
            vectorStore.delete(chunkIds);
        } catch (Exception e) {
            log.warn("Delete vectors failed, chunks={}", chunkIds.size(), e);
        }
    }

    /**
     * 一次保存涉及的向量变更
     *
     * @param documentId  文档 id
     * @param oldChunkIds 待清理的旧切块 id
     * @param documents   待写入的新向量
     */
    private record Indexed(Long documentId, List<String> oldChunkIds, List<Document> documents) {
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
