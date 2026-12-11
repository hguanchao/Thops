package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.KbAskDTO;
import com.th.devops.api.dto.KbDocumentDTO;
import com.th.devops.api.dto.query.KbDocumentQuery;
import com.th.devops.api.vo.KbAnswerVO;
import com.th.devops.api.vo.KbDocumentVO;
import com.th.devops.biz.service.IKbService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 知识库与问答
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/kb")
@Tag(name = "知识库", description = "RAG 知识问答API")
public class KbController {

    private final IKbService service;

    @PostMapping("/pageList")
    @PreAuthorize("thops:kb:pageList")
    @Operation(summary = "知识库-分页列表")
    public R<IPage<KbDocumentVO>> pageList(@RequestBody KbDocumentQuery body) {
        return R.data(service.pageList(body));
    }

    @GetMapping("/list")
    @PreAuthorize("thops:kb:pageList")
    @Operation(summary = "知识库-全部文档")
    public R<List<KbDocumentVO>> listAll() {
        return R.data(service.listAll());
    }

    @PostMapping("/save")
    @PreAuthorize("thops:kb:save")
    @Operation(summary = "知识库-保存文档")
    public R<String> save(@RequestBody @Valid KbDocumentDTO body) {
        return service.save(body) ? R.success("保存成功") : R.fail("保存失败");
    }

    @PostMapping("/deleted")
    @PreAuthorize("thops:kb:save")
    @Operation(summary = "知识库-删除文档")
    public R<String> deleted(@RequestBody List<Long> ids) {
        return service.delete(ids) ? R.success("删除成功") : R.fail("删除失败");
    }

    @PostMapping("/ask")
    @PreAuthorize("thops:kb:ask")
    @Operation(summary = "知识库-问答")
    public R<KbAnswerVO> ask(@RequestBody @Valid KbAskDTO body) {
        return R.data(service.ask(body));
    }
}
