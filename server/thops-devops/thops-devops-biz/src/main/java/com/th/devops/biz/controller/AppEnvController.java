package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.AppEnvDTO;
import com.th.devops.api.dto.query.AppEnvQuery;
import com.th.devops.api.vo.AppEnvVO;
import com.th.devops.biz.service.IAppEnvService;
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
 * 应用-环境绑定
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/appEnv")
@Tag(name = "应用环境绑定", description = "应用与环境绑定API")
public class AppEnvController {

    private final IAppEnvService service;

    @PostMapping("/pageList")
    @PreAuthorize("thops:appEnv:pageList")
    @Operation(summary = "应用环境-分页列表")
    public R<IPage<AppEnvVO>> pageList(@RequestBody AppEnvQuery body) {
        return R.data(service.pageList(body));
    }

    @PostMapping("/save")
    @PreAuthorize("thops:appEnv:save")
    @Operation(summary = "应用环境-保存")
    public R<String> save(@RequestBody @Valid AppEnvDTO body) {
        boolean isSuccess = service.save(body);
        return isSuccess ? R.success("保存成功") : R.fail("保存失败");
    }

    @PostMapping("/deleted")
    @PreAuthorize("thops:appEnv:deleted")
    @Operation(summary = "应用环境-删除")
    public R<String> deleted(@RequestBody List<Long> ids) {
        boolean isSuccess = service.deleted(ids);
        return isSuccess ? R.success("删除成功") : R.fail("删除失败");
    }
}
