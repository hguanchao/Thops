package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.query.ArtifactQuery;
import com.th.devops.api.vo.ArtifactDetailVO;
import com.th.devops.api.vo.ArtifactVO;
import com.th.devops.biz.annotation.AuditLog;
import com.th.devops.biz.service.IArtifactService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 制品管理
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/artifact")
@Tag(name = "制品管理", description = "制品API")
public class ArtifactController {

    private final IArtifactService service;

    @PostMapping("/pageList")
    @PreAuthorize("thops:artifact:pageList")
    @Operation(summary = "制品-分页列表")
    public R<IPage<ArtifactVO>> pageList(@RequestBody ArtifactQuery body) {
        return R.data(service.pageList(body));
    }

    @GetMapping("/detail")
    @PreAuthorize("thops:artifact:detail")
    @Operation(summary = "制品-详情")
    public R<ArtifactDetailVO> detail(@RequestParam Long id) {
        return R.data(service.detail(id));
    }

    @PostMapping("/promote")
    @PreAuthorize("thops:artifact:promote")
    @AuditLog(action = "promote", target = "artifact")
    @Operation(summary = "制品-晋级")
    public R<String> promote(@RequestParam Long id) {
        boolean isSuccess = service.promote(id);
        return isSuccess ? R.success("晋级成功") : R.fail("晋级失败");
    }

    @PostMapping("/deleted")
    @PreAuthorize("thops:artifact:deleted")
    @AuditLog(action = "deleted", target = "artifact")
    @Operation(summary = "制品-删除")
    public R<String> deleted(@RequestBody List<Long> ids) {
        boolean isSuccess = service.deleted(ids);
        return isSuccess ? R.success("删除成功") : R.fail("删除失败");
    }
}
