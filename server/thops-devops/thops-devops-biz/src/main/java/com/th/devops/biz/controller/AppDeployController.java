package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.AppDeployDTO;
import com.th.devops.api.dto.query.AppDeployQuery;
import com.th.devops.api.vo.AppDeployVO;
import com.th.devops.api.vo.ConnectTestVO;
import com.th.devops.biz.service.IAppDeployService;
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
 * 应用部署管理
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/appDeploy")
@Tag(name = "应用部署", description = "应用部署API")
public class AppDeployController {

    private final IAppDeployService service;

    @PostMapping("/pageList")
    @PreAuthorize("thops:appDeploy:pageList")
    @Operation(summary = "应用部署-分页列表")
    public R<IPage<AppDeployVO>> pageList(@RequestBody AppDeployQuery body) {
        return R.data(service.pageList(body));
    }

    @PostMapping("/save")
    @PreAuthorize("thops:appDeploy:save")
    @Operation(summary = "应用部署-保存")
    public R<String> save(@RequestBody @Valid AppDeployDTO body) {
        boolean isSuccess = service.save(body);
        return isSuccess ? R.success("保存成功") : R.fail("保存失败");
    }

    @GetMapping("/detail")
    @PreAuthorize("thops:appDeploy:detail")
    @Operation(summary = "应用部署-详情")
    public R<AppDeployVO> detail(@RequestParam Long id) {
        return R.data(service.detail(id));
    }

    @PostMapping("/deleted")
    @PreAuthorize("thops:appDeploy:deleted")
    @Operation(summary = "应用部署-删除")
    public R<String> deleted(@RequestBody List<Long> ids) {
        boolean isSuccess = service.deleted(ids);
        return isSuccess ? R.success("删除成功") : R.fail("删除失败");
    }

    @PostMapping("/test")
    @PreAuthorize("thops:appDeploy:test")
    @Operation(summary = "应用部署-连接测试")
    public R<ConnectTestVO> test(@RequestParam Long id) {
        return R.data(service.test(id));
    }
}
