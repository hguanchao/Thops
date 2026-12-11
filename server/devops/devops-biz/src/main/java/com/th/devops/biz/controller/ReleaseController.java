package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.ReleaseActionDTO;
import com.th.devops.api.dto.ReleaseSubmitDTO;
import com.th.devops.api.dto.query.ReleaseQuery;
import com.th.devops.api.entity.Release;
import com.th.devops.api.enums.ReleaseStatusEnum;
import com.th.devops.api.vo.ReleaseDetailVO;
import com.th.devops.api.vo.ReleaseVO;
import com.th.devops.biz.annotation.AuditLog;
import com.th.devops.biz.mapper.ReleaseMapper;
import com.th.devops.biz.service.IReleaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 部署发布
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/release")
@Tag(name = "部署发布", description = "发布单API")
public class ReleaseController {

    private final IReleaseService service;
    private final ReleaseMapper releaseMapper;

    @PostMapping("/submit")
    @PreAuthorize("thops:release:submit")
    @AuditLog(action = "submit", target = "release")
    @Operation(summary = "发布-提交")
    public R<Long> submit(@RequestBody @Valid ReleaseSubmitDTO body) {
        Long id = service.submit(body);
        Release release = releaseMapper.selectById(id);
        if (release != null && ReleaseStatusEnum.REJECTED.getCode().equals(release.getStatus())) {
            // 门禁未通过：返回明确错误码，同时带上已生成的发布单id，便于申请豁免
            return R.data(40006, id, release.getErrorMsg());
        }
        return R.data(id);
    }

    @PostMapping("/approve")
    @PreAuthorize("thops:release:approve")
    @AuditLog(action = "approve", target = "approval")
    @Operation(summary = "发布-审批通过")
    public R<String> approve(@RequestParam Long approvalId,
                             @RequestParam(required = false) String comment) {
        boolean isSuccess = service.approve(approvalId, comment);
        return isSuccess ? R.success("审批成功") : R.success("已处理");
    }

    @PostMapping("/reject")
    @PreAuthorize("thops:release:approve")
    @AuditLog(action = "reject", target = "approval")
    @Operation(summary = "发布-审批拒绝")
    public R<String> reject(@RequestParam Long approvalId,
                            @RequestParam(required = false) String comment) {
        boolean isSuccess = service.reject(approvalId, comment);
        return isSuccess ? R.success("已拒绝") : R.success("已处理");
    }

    @PostMapping("/rollback/{id}")
    @PreAuthorize("thops:release:rollback")
    @AuditLog(action = "rollback", target = "release")
    @Operation(summary = "发布-一键回滚")
    public R<Long> rollback(@PathVariable Long id, @RequestBody(required = false) ReleaseActionDTO body) {
        return R.data(service.rollback(id, body == null ? null : body.getComment()));
    }

    @PostMapping("/cancel")
    @PreAuthorize("thops:release:cancel")
    @AuditLog(action = "cancel", target = "release")
    @Operation(summary = "发布-取消")
    public R<String> cancel(@RequestParam Long id) {
        boolean isSuccess = service.cancel(id);
        return isSuccess ? R.success("已取消") : R.fail("取消失败");
    }

    @PostMapping("/pageList")
    @PreAuthorize("thops:release:pageList")
    @Operation(summary = "发布-分页列表")
    public R<IPage<ReleaseVO>> pageList(@RequestBody ReleaseQuery body) {
        return R.data(service.pageList(body));
    }

    @GetMapping("/detail")
    @PreAuthorize("thops:release:detail")
    @Operation(summary = "发布-详情")
    public R<ReleaseDetailVO> detail(@RequestParam Long id) {
        return R.data(service.detail(id));
    }
}
