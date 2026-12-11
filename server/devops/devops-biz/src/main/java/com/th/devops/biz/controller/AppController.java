package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.AppDTO;
import com.th.devops.api.dto.AppMemberDTO;
import com.th.devops.api.dto.RunStartDTO;
import com.th.devops.api.dto.query.AppQuery;
import com.th.devops.api.vo.AppMemberVO;
import com.th.devops.api.vo.AppOverviewVO;
import com.th.devops.api.vo.AppVO;
import com.th.devops.biz.annotation.AuditLog;
import com.th.devops.biz.service.IAppService;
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
 * 应用管理
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/app")
@Tag(name = "应用管理", description = "应用管理API")
public class AppController {

    private final IAppService service;

    @PostMapping("/pageList")
    @PreAuthorize("thops:app:pageList")
    @Operation(summary = "应用-分页列表")
    public R<IPage<AppVO>> pageList(@RequestBody AppQuery body) {
        return R.data(service.pageList(body));
    }

    @PostMapping("/save")
    @PreAuthorize("thops:app:save")
    @AuditLog(action = "save", target = "app")
    @Operation(summary = "应用-保存")
    public R<String> save(@RequestBody @Valid AppDTO body) {
        boolean isSuccess = service.save(body);
        return isSuccess ? R.success("保存成功") : R.fail("保存失败");
    }

    @GetMapping("/detail")
    @PreAuthorize("thops:app:detail")
    @Operation(summary = "应用-详情")
    public R<AppVO> detail(@RequestParam Long id) {
        return R.data(service.detail(id));
    }

    @PostMapping("/deleted")
    @PreAuthorize("thops:app:deleted")
    @AuditLog(action = "deleted", target = "app")
    @Operation(summary = "应用-删除")
    public R<String> deleted(@RequestBody List<Long> ids) {
        boolean isSuccess = service.deleted(ids);
        return isSuccess ? R.success("删除成功") : R.fail("删除失败");
    }

    @PostMapping("/archive")
    @PreAuthorize("thops:app:archive")
    @AuditLog(action = "archive", target = "app")
    @Operation(summary = "应用-归档")
    public R<String> archive(@RequestParam Long id) {
        boolean isSuccess = service.archive(id);
        return isSuccess ? R.success("归档成功") : R.fail("归档失败");
    }

    @PostMapping("/trigger")
    @PreAuthorize("thops:app:trigger")
    @AuditLog(action = "trigger", target = "app")
    @Operation(summary = "应用-发起构建")
    public R<Long> trigger(@RequestBody @Valid RunStartDTO body) {
        return R.data(service.trigger(body));
    }

    @GetMapping("/overview")
    @PreAuthorize("thops:app:overview")
    @Operation(summary = "应用-运行态概览")
    public R<AppOverviewVO> overview(@RequestParam Long id) {
        return R.data(service.overview(id));
    }

    @GetMapping("/member/list")
    @PreAuthorize("thops:app:member")
    @Operation(summary = "应用-成员列表")
    public R<List<AppMemberVO>> memberList(@RequestParam Long appId) {
        return R.data(service.memberList(appId));
    }

    @PostMapping("/member/save")
    @PreAuthorize("thops:app:member")
    @AuditLog(action = "save", target = "appMember")
    @Operation(summary = "应用-保存成员")
    public R<String> memberSave(@RequestBody @Valid AppMemberDTO body) {
        boolean isSuccess = service.memberSave(body);
        return isSuccess ? R.success("保存成功") : R.fail("保存失败");
    }

    @PostMapping("/member/deleted")
    @PreAuthorize("thops:app:member")
    @AuditLog(action = "deleted", target = "appMember")
    @Operation(summary = "应用-删除成员")
    public R<String> memberDeleted(@RequestBody List<Long> ids) {
        boolean isSuccess = service.memberDeleted(ids);
        return isSuccess ? R.success("删除成功") : R.fail("删除失败");
    }

    @PostMapping("/mainPipeline")
    @PreAuthorize("thops:app:save")
    @Operation(summary = "应用-设置主流水线")
    public R<String> mainPipeline(@RequestParam Long appId, @RequestParam(required = false) Long pipelineId) {
        boolean isSuccess = service.setMainPipeline(appId, pipelineId);
        return isSuccess ? R.success("设置成功") : R.fail("设置失败");
    }
}
