package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.ApprovalHandleDTO;
import com.th.devops.api.dto.query.ApprovalQuery;
import com.th.devops.api.vo.ApprovalVO;
import com.th.devops.biz.annotation.AuditLog;
import com.th.devops.biz.approval.ApprovalHandleResult;
import com.th.devops.biz.service.IApprovalService;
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

/**
 * 审批管理
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/approval")
@Tag(name = "审批管理", description = "审批API")
public class ApprovalController {

    private final IApprovalService service;

    @PostMapping("/pageList")
    @PreAuthorize("thops:approval:pageList")
    @Operation(summary = "审批-分页列表")
    public R<IPage<ApprovalVO>> pageList(@RequestBody ApprovalQuery body) {
        return R.data(service.pageList(body));
    }

    @GetMapping("/detail")
    @PreAuthorize("thops:approval:detail")
    @Operation(summary = "审批-详情")
    public R<ApprovalVO> detail(@RequestParam Long id) {
        return R.data(service.detail(id));
    }

    @PostMapping("/handle")
    @PreAuthorize("thops:release:approve")
    @AuditLog(action = "handle", target = "approval")
    @Operation(summary = "审批-平台处理")
    public R<String> handle(@RequestBody @Valid ApprovalHandleDTO body) {
        ApprovalHandleResult result = service.handle(body);
        return result.success() ? R.success(result.message()) : R.success(result.message());
    }
}
