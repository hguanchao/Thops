package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.RunStartDTO;
import com.th.devops.api.dto.query.RunQuery;
import com.th.devops.api.vo.RunDetailVO;
import com.th.devops.api.vo.RunTaskLogVO;
import com.th.devops.api.vo.RunVO;
import com.th.devops.biz.annotation.AuditLog;
import com.th.devops.biz.service.IRunService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 流水线运行
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/run")
@Tag(name = "运行管理", description = "运行API")
public class RunController {

    private final IRunService service;

    @PostMapping("/start")
    @PreAuthorize("thops:run:start")
    @AuditLog(action = "start", target = "run")
    @Operation(summary = "运行-手动触发")
    public R<Long> start(@RequestBody @Valid RunStartDTO body) {
        return R.data(service.start(body));
    }

    @PostMapping("/cancel")
    @PreAuthorize("thops:run:cancel")
    @AuditLog(action = "cancel", target = "run")
    @Operation(summary = "运行-取消")
    public R<String> cancel(@RequestParam Long id) {
        boolean isSuccess = service.cancel(id);
        return isSuccess ? R.success("已取消") : R.fail("取消失败");
    }

    @PostMapping("/pageList")
    @PreAuthorize("thops:run:pageList")
    @Operation(summary = "运行-分页列表")
    public R<IPage<RunVO>> pageList(@RequestBody RunQuery body) {
        return R.data(service.pageList(body));
    }

    @GetMapping("/detail")
    @PreAuthorize("thops:run:detail")
    @Operation(summary = "运行-详情")
    public R<RunDetailVO> detail(@RequestParam Long id) {
        return R.data(service.detail(id));
    }

    @GetMapping("/log")
    @PreAuthorize("thops:run:detail")
    @Operation(summary = "运行-日志")
    public R<List<RunTaskLogVO>> log(@RequestParam Long runId,
                                     @RequestParam(required = false) String stageKey,
                                     @RequestParam(required = false) String taskKey) {
        return R.data(service.logs(runId, stageKey, taskKey));
    }

    @GetMapping("/log/download")
    @PreAuthorize("thops:run:detail")
    @Operation(summary = "运行-下载日志")
    public ResponseEntity<byte[]> downloadLog(@RequestParam Long runId,
                                              @RequestParam(required = false) String stageKey) {
        List<RunTaskLogVO> logs = service.logs(runId, stageKey, null);
        String content = logs.stream()
                .map(item -> "===== " + item.getStageKey() + " / " + item.getTaskKey() + " =====\n" + item.getContent())
                .reduce((left, right) -> left + "\n" + right)
                .orElse("");
        byte[] bytes = content.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=run-" + runId + ".log")
                .contentType(MediaType.TEXT_PLAIN)
                .body(bytes);
    }
}
