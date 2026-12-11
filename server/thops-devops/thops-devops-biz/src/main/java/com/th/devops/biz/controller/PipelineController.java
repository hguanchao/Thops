package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.PipelineDTO;
import com.th.devops.api.dto.pipeline.PipelineDefinition;
import com.th.devops.api.dto.query.PipelineQuery;
import com.th.devops.api.vo.PipelineDetailVO;
import com.th.devops.api.vo.PipelineVO;
import com.th.devops.api.vo.PipelineVersionVO;
import com.th.devops.api.vo.PluginVO;
import com.th.devops.api.vo.VersionCompareVO;
import com.th.devops.biz.annotation.AuditLog;
import com.th.devops.biz.service.IPipelineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 流水线编排
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/pipeline")
@Tag(name = "流水线编排", description = "流水线API")
public class PipelineController {

    private final IPipelineService service;

    @PostMapping("/pageList")
    @PreAuthorize("thops:pipeline:pageList")
    @Operation(summary = "流水线-分页列表")
    public R<IPage<PipelineVO>> pageList(@RequestBody PipelineQuery body) {
        return R.data(service.pageList(body));
    }

    @PostMapping("/save")
    @PreAuthorize("thops:pipeline:save")
    @AuditLog(action = "save", target = "pipeline")
    @Operation(summary = "流水线-保存并生成版本")
    public R<String> save(@RequestBody @Valid PipelineDTO body) {
        boolean isSuccess = service.save(body);
        return isSuccess ? R.success("保存成功") : R.fail("保存失败");
    }

    @GetMapping("/detail")
    @PreAuthorize("thops:pipeline:detail")
    @Operation(summary = "流水线-详情")
    public R<PipelineDetailVO> detail(@RequestParam Long id) {
        return R.data(service.detail(id));
    }

    @PostMapping("/deleted")
    @PreAuthorize("thops:pipeline:deleted")
    @AuditLog(action = "deleted", target = "pipeline")
    @Operation(summary = "流水线-删除")
    public R<String> deleted(@RequestBody List<Long> ids) {
        boolean isSuccess = service.deleted(ids);
        return isSuccess ? R.success("删除成功") : R.fail("删除失败");
    }

    @PostMapping("/preview")
    @PreAuthorize("thops:pipeline:save")
    @Operation(summary = "流水线-保存前预览校验")
    public R<PipelineDefinition> preview(@RequestBody @Valid PipelineDTO body) {
        return R.data(service.preview(body));
    }

    @GetMapping("/plugins")
    @PreAuthorize("thops:pipeline:detail")
    @Operation(summary = "流水线-可用插件")
    public R<List<PluginVO>> plugins(@RequestParam(value = "pipelineId", required = false) Long pipelineId) {
        return R.data(service.plugins(pipelineId));
    }

    @GetMapping("/version/list")
    @PreAuthorize("thops:pipeline:detail")
    @Operation(summary = "流水线-版本列表")
    public R<List<PipelineVersionVO>> versionList(@RequestParam Long pipelineId) {
        return R.data(service.versionList(pipelineId));
    }

    @GetMapping("/version/detail")
    @PreAuthorize("thops:pipeline:detail")
    @Operation(summary = "流水线-指定版本详情")
    public R<PipelineDetailVO> versionDetail(@RequestParam Long pipelineId, @RequestParam Integer version) {
        return R.data(service.versionDetail(pipelineId, version));
    }

    @GetMapping("/version/compare")
    @PreAuthorize("thops:pipeline:detail")
    @Operation(summary = "流水线-版本对比")
    public R<VersionCompareVO> versionCompare(@RequestParam Long pipelineId,
                                              @RequestParam Integer left,
                                              @RequestParam Integer right) {
        return R.data(service.versionCompare(pipelineId, left, right));
    }

    @PostMapping("/version/rollback")
    @PreAuthorize("thops:pipeline:save")
    @AuditLog(action = "rollback", target = "pipeline")
    @Operation(summary = "流水线-回滚到历史版本")
    public R<Integer> versionRollback(@RequestParam Long pipelineId, @RequestParam Integer version) {
        return R.data(service.rollbackToVersion(pipelineId, version));
    }

    @PostMapping("/version/lock")
    @PreAuthorize("thops:pipeline:lock")
    @AuditLog(action = "lock", target = "pipeline")
    @Operation(summary = "流水线-锁定/解锁版本")
    public R<String> lock(@RequestParam Long pipelineId,
                          @RequestParam Integer version,
                          @RequestParam(defaultValue = "1") Integer locked) {
        boolean isSuccess = service.lock(pipelineId, version, locked);
        return isSuccess ? R.success("操作成功") : R.fail("操作失败");
    }
}
