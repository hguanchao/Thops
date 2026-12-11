package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.http.R;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.PluginDTO;
import com.th.devops.api.dto.PluginGrantDTO;
import com.th.devops.api.dto.PluginPublishDTO;
import com.th.devops.api.dto.PluginVersionDTO;
import com.th.devops.api.dto.query.PluginQuery;
import com.th.devops.api.vo.PluginDetailVO;
import com.th.devops.api.vo.PluginGrantVO;
import com.th.devops.api.vo.PluginMarketVO;
import com.th.devops.biz.service.IPluginService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

/**
 * 任务市场
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/plugin")
@Tag(name = "任务市场", description = "插件市场API")
public class PluginController {

    private final IPluginService service;

    @PostMapping("/pageList")
    @PreAuthorize("thops:plugin:pageList")
    @Operation(summary = "市场-分页列表")
    public R<IPage<PluginMarketVO>> pageList(@RequestBody PluginQuery body) {
        return R.data(service.pageList(body));
    }

    @GetMapping("/detail")
    @PreAuthorize("thops:plugin:pageList")
    @Operation(summary = "市场-插件详情")
    public R<PluginDetailVO> detail(@RequestParam Long id) {
        return R.data(service.detail(id));
    }

    @GetMapping("/grants")
    @PreAuthorize("thops:plugin:grant")
    @Operation(summary = "市场-授权列表")
    public R<List<PluginGrantVO>> grants(@RequestParam Long pluginId) {
        return R.data(service.grants(pluginId));
    }

    @PostMapping("/save")
    @PreAuthorize("thops:plugin:save")
    @Operation(summary = "市场-注册插件")
    public R<String> save(@RequestBody @Valid PluginDTO body) {
        return service.save(body) ? R.success("保存成功") : R.fail("保存失败");
    }

    @PostMapping("/offline")
    @PreAuthorize("thops:plugin:save")
    @Operation(summary = "市场-下架插件")
    public R<String> offline(@RequestParam Long id) {
        return service.offline(id) ? R.success("已下架") : R.fail("操作失败");
    }

    @PostMapping("/rate")
    @PreAuthorize("thops:plugin:rate")
    @Operation(summary = "市场-评分")
    public R<String> rate(@RequestParam Long id, @RequestParam BigDecimal rating) {
        return service.rate(id, rating) ? R.success("评分成功") : R.fail("操作失败");
    }

    @PostMapping("/version")
    @PreAuthorize("thops:plugin:save")
    @Operation(summary = "市场-注册版本")
    public R<Long> addVersion(@RequestBody @Valid PluginVersionDTO body) {
        return R.data(service.addVersion(body));
    }

    @PostMapping("/grant")
    @PreAuthorize("thops:plugin:grant")
    @Operation(summary = "市场-授权项目")
    public R<String> grant(@RequestBody @Valid PluginGrantDTO body) {
        return service.grant(body) ? R.success("授权成功") : R.fail("操作失败");
    }

    @PostMapping("/revoke")
    @PreAuthorize("thops:plugin:grant")
    @Operation(summary = "市场-取消授权")
    public R<String> revoke(@RequestParam Long id) {
        return service.revoke(id) ? R.success("已取消授权") : R.fail("操作失败");
    }

    /**
     * CLI 发布：multipart 上传 meta.json 与插件 zip 包
     */
    @PostMapping("/publish")
    @PreAuthorize("thops:plugin:publish")
    @Operation(summary = "市场-CLI 发布插件")
    public R<Long> publish(@RequestPart("meta") String meta,
                           @RequestPart(value = "package", required = false) MultipartFile pluginPackage) {
        PluginPublishDTO body = JsonUtil.toBean(meta, PluginPublishDTO.class);
        if (body == null || StrUtil.isBlank(body.getCode()) || StrUtil.isBlank(body.getName())
                || StrUtil.isBlank(body.getVersion())) {
            throw new ServiceException("插件元信息缺少必填项 code/name/version");
        }
        if (pluginPackage == null || pluginPackage.isEmpty()) {
            throw new ServiceException("插件包不能为空");
        }
        return R.data(service.publish(body));
    }
}
