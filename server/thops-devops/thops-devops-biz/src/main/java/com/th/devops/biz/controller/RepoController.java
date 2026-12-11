package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.RepoDTO;
import com.th.devops.api.dto.query.RepoQuery;
import com.th.devops.api.vo.RepoTestVO;
import com.th.devops.api.vo.RepoVO;
import com.th.devops.biz.annotation.AuditLog;
import com.th.devops.biz.service.IRepoService;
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
 * 代码源管理
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/repo")
@Tag(name = "代码源管理", description = "代码源管理API")
public class RepoController {

    private final IRepoService service;

    @PostMapping("/pageList")
    @PreAuthorize("thops:repo:pageList")
    @Operation(summary = "代码源-分页列表")
    public R<IPage<RepoVO>> pageList(@RequestBody RepoQuery body) {
        return R.data(service.pageList(body));
    }

    @PostMapping("/save")
    @PreAuthorize("thops:repo:save")
    @AuditLog(action = "save", target = "repo")
    @Operation(summary = "代码源-保存")
    public R<String> save(@RequestBody @Valid RepoDTO body) {
        boolean isSuccess = service.save(body);
        return isSuccess ? R.success("保存成功") : R.fail("保存失败");
    }

    @GetMapping("/detail")
    @PreAuthorize("thops:repo:detail")
    @Operation(summary = "代码源-详情")
    public R<RepoVO> detail(@RequestParam Long id) {
        return R.data(service.detail(id));
    }

    @PostMapping("/deleted")
    @PreAuthorize("thops:repo:deleted")
    @AuditLog(action = "deleted", target = "repo")
    @Operation(summary = "代码源-删除")
    public R<String> deleted(@RequestBody List<Long> ids) {
        boolean isSuccess = service.deleted(ids);
        return isSuccess ? R.success("删除成功") : R.fail("删除失败");
    }

    @PostMapping("/test")
    @PreAuthorize("thops:repo:test")
    @Operation(summary = "代码源-连通性测试")
    public R<RepoTestVO> test(@RequestBody @Valid RepoDTO body) {
        return R.data(service.test(body));
    }
}
