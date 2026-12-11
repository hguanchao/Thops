package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.ProjectDTO;
import com.th.devops.api.dto.query.ProjectQuery;
import com.th.devops.api.vo.ProjectVO;
import com.th.devops.biz.annotation.AuditLog;
import com.th.devops.biz.service.IProjectService;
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
 * 项目管理
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/project")
@Tag(name = "项目管理", description = "项目API")
public class ProjectController {

    private final IProjectService service;

    @PostMapping("/pageList")
    @PreAuthorize("thops:project:pageList")
    @Operation(summary = "项目-分页列表")
    public R<IPage<ProjectVO>> pageList(@RequestBody ProjectQuery body) {
        return R.data(service.pageList(body));
    }

    @GetMapping("/list")
    @PreAuthorize("thops:project:pageList")
    @Operation(summary = "项目-全部列表")
    public R<List<ProjectVO>> list() {
        return R.data(service.listAll());
    }

    @PostMapping("/save")
    @PreAuthorize("thops:project:save")
    @AuditLog(action = "save", target = "project")
    @Operation(summary = "项目-保存")
    public R<String> save(@RequestBody @Valid ProjectDTO body) {
        boolean isSuccess = service.save(body);
        return isSuccess ? R.success("保存成功") : R.fail("保存失败");
    }

    @PostMapping("/deleted")
    @PreAuthorize("thops:project:deleted")
    @AuditLog(action = "deleted", target = "project")
    @Operation(summary = "项目-删除")
    public R<String> deleted(@RequestBody List<Long> ids) {
        boolean isSuccess = service.deleted(ids);
        return isSuccess ? R.success("删除成功") : R.fail("删除失败");
    }
}
