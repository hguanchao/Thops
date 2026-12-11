package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.GateExemptDTO;
import com.th.devops.api.dto.query.GateQuery;
import com.th.devops.api.vo.GateResultVO;
import com.th.devops.biz.annotation.AuditLog;
import com.th.devops.biz.service.IGateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 门禁查询与豁免
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/gate")
@Tag(name = "门禁", description = "门禁结果与豁免")
public class GateController {

    private final IGateService service;

    @PostMapping("/pageList")
    @PreAuthorize("thops:gate:pageList")
    @Operation(summary = "门禁-结果分页")
    public R<IPage<GateResultVO>> pageList(@RequestBody GateQuery body) {
        return R.data(service.pageList(body));
    }

    @PostMapping("/exempt")
    @PreAuthorize("thops:gate:exempt")
    @AuditLog(action = "exempt", target = "release", snapshot = false)
    @Operation(summary = "门禁-申请豁免")
    public R<Long> exempt(@RequestBody @Valid GateExemptDTO body) {
        return R.data(service.requestExempt(body));
    }
}
