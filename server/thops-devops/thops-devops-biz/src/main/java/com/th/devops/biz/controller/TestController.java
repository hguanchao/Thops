package com.th.devops.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.core.http.R;
import com.th.common.security.annotation.PreAuthorize;
import com.th.devops.api.dto.TestCaseDTO;
import com.th.devops.api.dto.TestExecuteDTO;
import com.th.devops.api.dto.query.TestCaseQuery;
import com.th.devops.api.dto.query.TestExecutionQuery;
import com.th.devops.api.vo.TestCaseVO;
import com.th.devops.api.vo.TestExecutionVO;
import com.th.devops.biz.service.ITestService;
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
 * 测试管理
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/test")
@Tag(name = "测试管理", description = "测试用例与执行API")
public class TestController {

    private final ITestService service;

    @PostMapping("/case/pageList")
    @PreAuthorize("thops:test:pageList")
    @Operation(summary = "用例-分页列表")
    public R<IPage<TestCaseVO>> casePageList(@RequestBody TestCaseQuery body) {
        return R.data(service.casePageList(body));
    }

    @GetMapping("/case/list")
    @PreAuthorize("thops:test:pageList")
    @Operation(summary = "用例-全部列表")
    public R<List<TestCaseVO>> caseList(@RequestParam(required = false) Long appId) {
        return R.data(service.listCases(appId));
    }

    @PostMapping("/case/save")
    @PreAuthorize("thops:test:save")
    @Operation(summary = "用例-保存")
    public R<String> caseSave(@RequestBody @Valid TestCaseDTO body) {
        return service.saveCase(body) ? R.success("保存成功") : R.fail("保存失败");
    }

    @PostMapping("/case/deleted")
    @PreAuthorize("thops:test:save")
    @Operation(summary = "用例-删除")
    public R<String> caseDeleted(@RequestBody List<Long> ids) {
        return service.deleteCases(ids) ? R.success("删除成功") : R.fail("删除失败");
    }

    @PostMapping("/execute")
    @PreAuthorize("thops:test:execute")
    @Operation(summary = "执行-提交结果")
    public R<Long> execute(@RequestBody @Valid TestExecuteDTO body) {
        return R.data(service.execute(body));
    }

    @PostMapping("/execution/pageList")
    @PreAuthorize("thops:test:pageList")
    @Operation(summary = "执行-分页列表")
    public R<IPage<TestExecutionVO>> executionPageList(@RequestBody TestExecutionQuery body) {
        return R.data(service.executionPageList(body));
    }
}
