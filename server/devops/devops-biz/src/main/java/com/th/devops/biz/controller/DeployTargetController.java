package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.DeployTargetDTO;
import com.th.devops.api.dto.query.DeployTargetQuery;
import com.th.devops.api.vo.ConnectTestVO;
import com.th.devops.api.vo.DeployTargetVO;
import com.th.devops.biz.service.IDeployTargetService;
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
 * 部署目标管理
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/deployTarget")
@Tag(name = "部署目标", description = "部署目标API")
public class DeployTargetController {

    private final IDeployTargetService service;

    @PostMapping("/pageList")
    @PreAuthorize("thops:deployTarget:pageList")
    @Operation(summary = "部署目标-分页列表")
    public R<IPage<DeployTargetVO>> pageList(@RequestBody DeployTargetQuery body) {
        return R.data(service.pageList(body));
    }

    @PostMapping("/save")
    @PreAuthorize("thops:deployTarget:save")
    @Operation(summary = "部署目标-保存")
    public R<String> save(@RequestBody @Valid DeployTargetDTO body) {
        boolean isSuccess = service.save(body);
        return isSuccess ? R.success("保存成功") : R.fail("保存失败");
    }

    @GetMapping("/detail")
    @PreAuthorize("thops:deployTarget:detail")
    @Operation(summary = "部署目标-详情")
    public R<DeployTargetVO> detail(@RequestParam Long id) {
        return R.data(service.detail(id));
    }

    @PostMapping("/deleted")
    @PreAuthorize("thops:deployTarget:deleted")
    @Operation(summary = "部署目标-删除")
    public R<String> deleted(@RequestBody List<Long> ids) {
        boolean isSuccess = service.deleted(ids);
        return isSuccess ? R.success("删除成功") : R.fail("删除失败");
    }

    @PostMapping("/test")
    @PreAuthorize("thops:deployTarget:test")
    @Operation(summary = "部署目标-连接测试")
    public R<ConnectTestVO> test(@RequestParam Long id) {
        return R.data(service.test(id));
    }
}
