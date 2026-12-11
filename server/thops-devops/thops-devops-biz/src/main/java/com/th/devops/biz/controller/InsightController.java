package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.query.AuditQuery;
import com.th.devops.api.dto.query.StatQuery;
import com.th.devops.api.vo.AuditVO;
import com.th.devops.api.vo.AiStatVO;
import com.th.devops.api.vo.DoraVO;
import com.th.devops.api.vo.StatVO;
import com.th.devops.api.vo.TraceVO;
import com.th.devops.biz.service.IInsightService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 统计与审计
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/insight")
@Tag(name = "审计与统计", description = "审计、统计、DORA、追溯与导出")
public class InsightController {

    private final IInsightService service;

    @PostMapping("/audit")
    @PreAuthorize("thops:insight:audit")
    @Operation(summary = "审计-分页")
    public R<IPage<AuditVO>> audit(@RequestBody AuditQuery body) {
        return R.data(service.auditPage(body));
    }

    @PostMapping("/stat")
    @PreAuthorize("thops:insight:stat")
    @Operation(summary = "统计-构建/发布")
    public R<List<StatVO>> stat(@RequestBody StatQuery body) {
        return R.data(service.stat(body));
    }

    @PostMapping("/stat/aggregate")
    @PreAuthorize("thops:insight:stat")
    @Operation(summary = "统计-手动聚合指定日期")
    public R<String> aggregate(@RequestParam(required = false) String date) {
        service.aggregate(date);
        return R.success("聚合完成");
    }

    @PostMapping("/dora")
    @PreAuthorize("thops:insight:stat")
    @Operation(summary = "统计-DORA指标")
    public R<DoraVO> dora(@RequestBody StatQuery body) {
        return R.data(service.dora(body));
    }

    @GetMapping("/ai")
    @PreAuthorize("thops:insight:stat")
    @Operation(summary = "统计-AI归因采纳率")
    public R<AiStatVO> aiStat() {
        return R.data(service.aiStat());
    }

    @GetMapping("/trace/{releaseId}")
    @PreAuthorize("thops:insight:trace")
    @Operation(summary = "追溯-发布全链路")
    public R<TraceVO> trace(@PathVariable Long releaseId) {
        return R.data(service.trace(releaseId));
    }

    @PostMapping("/export/audit")
    @PreAuthorize("thops:insight:export")
    @Operation(summary = "导出-审计")
    public void exportAudit(@RequestBody AuditQuery body, HttpServletResponse response) {
        service.exportAudit(body, response);
    }

    @PostMapping("/export/stat")
    @PreAuthorize("thops:insight:export")
    @Operation(summary = "导出-统计")
    public void exportStat(@RequestBody StatQuery body, HttpServletResponse response) {
        service.exportStat(body, response);
    }
}
