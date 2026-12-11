package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.NotifyChannelDTO;
import com.th.devops.api.dto.query.NotifyQuery;
import com.th.devops.api.entity.NotifyChannel;
import com.th.devops.api.vo.NotifyChannelVO;
import com.th.devops.api.vo.NotifyRecordVO;
import com.th.devops.biz.annotation.AuditLog;
import com.th.devops.biz.service.INotifyChannelService;
import com.th.devops.biz.service.INotifyService;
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
 * 通知与集成
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/notify")
@Tag(name = "通知", description = "通知渠道与记录API")
public class NotifyController {

    private final INotifyService notifyService;
    private final INotifyChannelService channelService;

    @PostMapping("/pageList")
    @PreAuthorize("thops:notify:pageList")
    @Operation(summary = "通知记录-分页")
    public R<IPage<NotifyRecordVO>> pageList(@RequestBody NotifyQuery body) {
        return R.data(notifyService.pageList(body));
    }

    @PostMapping("/resend")
    @PreAuthorize("thops:notify:resend")
    @AuditLog(action = "resend", target = "notify")
    @Operation(summary = "通知记录-重发")
    public R<String> resend(@RequestParam Long id) {
        boolean isSuccess = notifyService.resend(id);
        return isSuccess ? R.success("重发成功") : R.fail("重发失败");
    }

    @GetMapping("/channel/pageList")
    @PreAuthorize("thops:notify:channel")
    @Operation(summary = "通知渠道-列表")
    public R<List<NotifyChannelVO>> channelPageList() {
        return R.data(channelService.pageList());
    }

    @PostMapping("/channel/save")
    @PreAuthorize("thops:notify:channel")
    @AuditLog(action = "save", target = "notifyChannel")
    @Operation(summary = "通知渠道-保存")
    public R<String> channelSave(@RequestBody @Valid NotifyChannelDTO body) {
        boolean isSuccess = channelService.save(body);
        return isSuccess ? R.success("保存成功") : R.fail("保存失败");
    }

    @PostMapping("/channel/deleted")
    @PreAuthorize("thops:notify:channel")
    @AuditLog(action = "deleted", target = "notifyChannel")
    @Operation(summary = "通知渠道-删除")
    public R<String> channelDeleted(@RequestBody List<Long> ids) {
        boolean isSuccess = channelService.deleted(ids);
        return isSuccess ? R.success("删除成功") : R.fail("删除失败");
    }

    @GetMapping("/channel/enabled")
    @PreAuthorize("thops:notify:pageList")
    @Operation(summary = "通知渠道-启用列表")
    public R<List<NotifyChannel>> channelEnabled() {
        return R.data(channelService.listEnabled());
    }
}
