package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.th.devops.api.dto.KbAskDTO;
import com.th.devops.api.dto.KbDocumentDTO;
import com.th.devops.api.entity.KbChunk;
import com.th.devops.api.entity.KbDocument;
import com.th.devops.api.vo.KbAnswerVO;
import com.th.devops.biz.ai.AiGateway;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.insight.KbSearchRow;
import com.th.devops.biz.mapper.KbChunkMapper;
import com.th.devops.biz.mapper.KbDocumentMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KbServiceImplTest {

    /** 1200 字，默认块长下切成两块 */
    private static final String LONG_CONTENT = "回滚前先确认版本号。".repeat(120);

    @Mock
    private KbDocumentMapper documentMapper;
    @Mock
    private KbChunkMapper chunkMapper;
    @Mock
    private VectorStore vectorStore;
    @Mock
    private AiGateway aiGateway;
    @Mock
    private AuditService auditService;
    @Mock
    private TransactionTemplate transactionTemplate;
    @InjectMocks
    private KbServiceImpl service;
    @Captor
    private ArgumentCaptor<List<Document>> documentsCaptor;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, KbDocument.class);
        TableInfoHelper.initTableInfo(assistant, KbChunk.class);
    }

    @BeforeEach
    void injectBaseMapper() {
        ReflectionTestUtils.setField(service, "baseMapper", documentMapper);
    }

    @Test
    void saveIndexesNewChunksWithChunkIdAsVectorId() {
        stubTransaction();
        stubDocumentSaved(100L);
        when(chunkMapper.insert(any(KbChunk.class))).thenAnswer(invocation -> {
            KbChunk chunk = invocation.getArgument(0);
            chunk.setId(10L + chunk.getChunkIndex());
            return 1;
        });

        assertTrue(service.save(document(null, LONG_CONTENT)));

        verify(vectorStore, never()).delete(ArgumentMatchers.<List<String>>any());
        verify(vectorStore).add(documentsCaptor.capture());
        List<Document> indexed = documentsCaptor.getValue();
        assertEquals(List.of("10", "11"), indexed.stream().map(Document::getId).toList());
        assertTrue(indexed.get(0).getText().startsWith("回滚前先确认版本号。回滚前先确认版本号。"));
        verify(auditService).record(eq("save"), eq("kbDocument"), eq(100L), isNull(), any(KbDocument.class));
    }

    @Test
    void updateDeletesVectorsOfReplacedChunksBeforeIndexing() {
        stubTransaction();
        KbDocument existing = new KbDocument();
        existing.setId(5L);
        when(documentMapper.selectById(5L)).thenReturn(existing);
        stubDocumentSaved(5L);
        when(chunkMapper.selectObjs(ArgumentMatchers.<Wrapper<KbChunk>>any())).thenReturn(List.of(1L, 2L));
        when(chunkMapper.insert(any(KbChunk.class))).thenAnswer(invocation -> {
            KbChunk chunk = invocation.getArgument(0);
            chunk.setId(20L + chunk.getChunkIndex());
            return 1;
        });

        assertTrue(service.save(document(5L, "更新后的内容。")));

        // 先删旧切块的向量，再写新切块的向量
        InOrder inOrder = inOrder(vectorStore);
        inOrder.verify(vectorStore).delete(List.of("1", "2"));
        inOrder.verify(vectorStore).add(documentsCaptor.capture());
        assertEquals(List.of("20"), documentsCaptor.getValue().stream().map(Document::getId).toList());
    }

    @Test
    void saveFailureLeavesVectorsUntouched() {
        stubTransaction();

        assertFalse(service.save(document(null, "内容。")));

        verifyNoInteractions(vectorStore);
    }

    @Test
    void vectorStoreFailureDoesNotFailSave() {
        stubTransaction();
        stubDocumentSaved(7L);
        when(chunkMapper.insert(any(KbChunk.class))).thenReturn(1);
        doThrow(new IllegalStateException("vector store down")).when(vectorStore).add(any());

        assertTrue(service.save(document(null, "内容。")));
    }

    @Test
    void deleteRemovesVectorsOfDeletedChunks() {
        stubTransaction();
        when(documentMapper.deleteByIds(List.of(5L))).thenReturn(1);
        when(chunkMapper.selectObjs(ArgumentMatchers.<Wrapper<KbChunk>>any())).thenReturn(List.of(1L, 2L));

        assertTrue(service.delete(List.of(5L)));

        verify(vectorStore).delete(List.of("1", "2"));
    }

    @Test
    void deleteKeepsVectorsWhenNothingRemoved() {
        stubTransaction();

        assertFalse(service.delete(List.of(5L)));

        verifyNoInteractions(vectorStore);
    }

    @Test
    void askRanksChunkHitByBothRoutesFirst() throws Exception {
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(
                List.of(vector("11", "向量片段"), vector("12", "仅向量")));
        when(chunkMapper.searchByIds(List.of(11L, 12L), "运维")).thenReturn(List.of(
                row(11L, 1L, 0, "向量片段"), row(12L, 1L, 1, "仅向量")));
        when(chunkMapper.search("如何回滚", "运维", 5)).thenReturn(List.of(
                row(11L, 1L, 0, "向量片段"), row(13L, 2L, 0, "仅全文")));
        when(aiGateway.chat(any())).thenReturn("答案");

        KbAnswerVO answer = service.ask(question("如何回滚", "运维"));

        assertEquals(1, answer.getSource());
        assertEquals("答案", answer.getAnswer());
        // 两路都命中的 1-0 排最前，其余按 RRF 名次并列时向量命中在前
        assertEquals(List.of("1-0", "1-1", "2-0"), keys(answer));
        assertEquals(List.of(1L, 2L), answer.getDocumentIds());
    }

    @Test
    void askFallsBackToKeywordOnlyWhenVectorStoreFails() throws Exception {
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenThrow(new IllegalStateException("embedding down"));
        when(chunkMapper.search("如何回滚", null, 5)).thenReturn(List.of(row(13L, 2L, 0, "仅全文")));
        when(aiGateway.chat(any())).thenReturn("答案");

        KbAnswerVO answer = service.ask(question("如何回滚", null));

        assertEquals(1, answer.getSource());
        assertEquals(List.of("2-0"), keys(answer));
    }

    @Test
    void askWithoutHitsAnswersWithoutAi() throws Exception {
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());
        when(chunkMapper.search("如何回滚", null, 5)).thenReturn(List.of());

        KbAnswerVO answer = service.ask(question("如何回滚", null));

        assertEquals(2, answer.getSource());
        assertTrue(answer.getHits().isEmpty());
        verifyNoInteractions(aiGateway);
    }

    @Test
    void askFallsBackToChunksWhenAiFails() throws Exception {
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());
        when(chunkMapper.search("如何回滚", null, 5)).thenReturn(List.of(row(13L, 2L, 0, "仅全文")));
        when(aiGateway.chat(any())).thenThrow(new IllegalStateException("ai down"));

        KbAnswerVO answer = service.ask(question("如何回滚", null));

        assertEquals(2, answer.getSource());
        assertTrue(answer.getAnswer().contains("仅全文"));
    }

    @Test
    void keywordSearchFailurePropagates() throws Exception {
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());
        when(chunkMapper.search(any(), any(), anyInt())).thenThrow(new DataAccessResourceFailureException("db down"));

        assertThrows(DataAccessResourceFailureException.class, () -> service.ask(question("如何回滚", null)));
    }

    /** 事务内的入库逻辑直接执行，这样才会走到提交之后的向量写入 */
    private void stubTransaction() {
        when(transactionTemplate.execute(any())).thenAnswer(invocation ->
                ((TransactionCallback<?>) invocation.getArgument(0)).doInTransaction(null));
    }

    /** 模拟文档保存成功，由 MyBatis-Plus 回填主键 */
    private void stubDocumentSaved(Long id) {
        when(documentMapper.insertOrUpdate(any(KbDocument.class))).thenAnswer(invocation -> {
            invocation.<KbDocument>getArgument(0).setId(id);
            return true;
        });
    }

    private KbDocumentDTO document(Long id, String content) {
        KbDocumentDTO body = new KbDocumentDTO();
        body.setId(id);
        body.setTitle("回滚手册");
        body.setContent(content);
        return body;
    }

    private KbAskDTO question(String text, String category) {
        KbAskDTO body = new KbAskDTO();
        body.setQuestion(text);
        body.setCategory(category);
        return body;
    }

    private Document vector(String chunkId, String text) {
        return Document.builder().id(chunkId).text(text).build();
    }

    private KbSearchRow row(Long chunkId, Long documentId, int chunkIndex, String content) {
        KbSearchRow row = new KbSearchRow();
        row.setChunkId(chunkId);
        row.setDocumentId(documentId);
        row.setTitle("文档" + documentId);
        row.setChunkIndex(chunkIndex);
        row.setContent(content);
        return row;
    }

    /** 命中片段没有暴露切块 id，用「文档id-块序号」标识 */
    private List<String> keys(KbAnswerVO answer) {
        return answer.getHits().stream().map(hit -> hit.getDocumentId() + "-" + hit.getChunkIndex()).toList();
    }
}
