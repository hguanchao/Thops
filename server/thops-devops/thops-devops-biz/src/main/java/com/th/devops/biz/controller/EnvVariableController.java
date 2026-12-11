package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.EnvVariableDTO;
import com.th.devops.api.dto.query.EnvVariableQuery;
import com.th.devops.api.vo.EnvVariableVO;
import com.th.devops.biz.service.IEnvVariableService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 环境变量管理
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/envVar")
@Tag(name = "环境变量", description = "环境变量API")
public class EnvVariableController {

    private final IEnvVariableService service;

    @PostMapping("/pageList")
    @PreAuthorize("thops:envVar:pageList")
    @Operation(summary = "环境变量-分页列表")
    public R<IPage<EnvVariableVO>> pageList(@RequestBody EnvVariableQuery body) {
        return R.data(service.pageList(body));
    }

    @PostMapping("/save")
    @PreAuthorize("thops:envVar:save")
    @Operation(summary = "环境变量-保存")
    public R<String> save(@RequestBody @Valid EnvVariableDTO body) {
        boolean isSuccess = service.save(body);
        return isSuccess ? R.success("保存成功") : R.fail("保存失败");
    }

    @PostMapping("/deleted")
    @PreAuthorize("thops:envVar:deleted")
    @Operation(summary = "环境变量-删除")
    public R<String> deleted(@RequestBody List<Long> ids) {
        boolean isSuccess = service.deleted(ids);
        return isSuccess ? R.success("删除成功") : R.fail("删除失败");
    }
}
