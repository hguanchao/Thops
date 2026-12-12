package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.EnvDTO;
import com.th.devops.api.dto.query.EnvQuery;
import com.th.devops.api.vo.EnvVO;
import com.th.devops.biz.service.IEnvService;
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
 * 环境管理
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/env")
@Tag(name = "环境管理", description = "环境API")
public class EnvController {

    private final IEnvService service;

    @PostMapping("/pageList")
    @PreAuthorize("thops:env:pageList")
    @Operation(summary = "环境-分页列表")
    public R<IPage<EnvVO>> pageList(@RequestBody EnvQuery body) {
        return R.data(service.pageList(body));
    }

    @GetMapping("/list")
    @PreAuthorize("thops:env:pageList")
    @Operation(summary = "环境-全部列表")
    public R<List<EnvVO>> list(@RequestParam(required = false) Long appId) {
        return R.data(service.listAll(appId));
    }

    @PostMapping("/save")
    @PreAuthorize("thops:env:save")
    @Operation(summary = "环境-保存")
    public R<String> save(@RequestBody @Valid EnvDTO body) {
        boolean isSuccess = service.save(body);
        return isSuccess ? R.success("保存成功") : R.fail("保存失败");
    }

    @GetMapping("/detail")
    @PreAuthorize("thops:env:detail")
    @Operation(summary = "环境-详情")
    public R<EnvVO> detail(@RequestParam Long id) {
        return R.data(service.detail(id));
    }

    @PostMapping("/deleted")
    @PreAuthorize("thops:env:deleted")
    @Operation(summary = "环境-删除")
    public R<String> deleted(@RequestBody List<Long> ids) {
        boolean isSuccess = service.deleted(ids);
        return isSuccess ? R.success("删除成功") : R.fail("删除失败");
    }
}
