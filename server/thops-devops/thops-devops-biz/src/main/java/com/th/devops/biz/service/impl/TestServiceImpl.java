package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.jdbc.provider.Page;
import com.th.common.security.utils.AuthUtil;
import com.th.devops.api.dto.TestCaseDTO;
import com.th.devops.api.dto.TestExecuteDTO;
import com.th.devops.api.dto.query.TestCaseQuery;
import com.th.devops.api.dto.query.TestExecutionQuery;
import com.th.devops.api.entity.TestCase;
import com.th.devops.api.entity.TestExecution;
import com.th.devops.api.enums.TestCaseTypeEnum;
import com.th.devops.api.enums.TestResultEnum;
import com.th.devops.api.vo.TestCaseVO;
import com.th.devops.api.vo.TestExecutionVO;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.TestCaseMapper;
import com.th.devops.biz.mapper.TestExecutionMapper;
import com.th.devops.biz.service.ITestService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 测试管理服务实现
 */
@Service
@RequiredArgsConstructor
public class TestServiceImpl extends ServiceImpl<TestCaseMapper, TestCase> implements ITestService {

    private final TestExecutionMapper executionMapper;
    private final AuditService auditService;

    @Override
    public IPage<TestCaseVO> casePageList(TestCaseQuery body) {
        var wrapper = Wrappers.<TestCase>lambdaQuery()
                .eq(ObjUtil.isNotEmpty(body.getAppId()), TestCase::getAppId, body.getAppId())
                .and(StrUtil.isNotBlank(body.getKeyword()), q -> q.like(TestCase::getName, body.getKeyword())
                        .or().like(TestCase::getCode, body.getKeyword()))
                .eq(ObjUtil.isNotEmpty(body.getType()), TestCase::getType, body.getType())
                .eq(ObjUtil.isNotEmpty(body.getStatus()), TestCase::getStatus, body.getStatus())
                .orderByAsc(TestCase::getPriority).orderByAsc(TestCase::getId);
        IPage<TestCase> page = page(Page.create(body), wrapper);
        IPage<TestCaseVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(toVO(page.getRecords()));
        return result;
    }

    @Override
    public List<TestCaseVO> listCases(Long appId) {
        return toVO(list(Wrappers.<TestCase>lambdaQuery()
                .eq(ObjUtil.isNotEmpty(appId), TestCase::getAppId, appId)
                .eq(TestCase::getStatus, 1)
                .orderByAsc(TestCase::getPriority).orderByAsc(TestCase::getId)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveCase(TestCaseDTO body) {
        if (body.getType() != null && TestCaseTypeEnum.of(body.getType()) == null) {
            throw new ServiceException("用例类型不合法");
        }
        long count = count(Wrappers.<TestCase>lambdaQuery()
                .eq(TestCase::getAppId, body.getAppId())
                .eq(TestCase::getCode, body.getCode())
                .ne(ObjUtil.isNotEmpty(body.getId()), TestCase::getId, body.getId()));
        if (count > 0) {
            throw new ServiceException("同一应用下用例编码[" + body.getCode() + "]已存在");
        }
        TestCase existing = ObjUtil.isEmpty(body.getId()) ? null : getById(body.getId());
        if (ObjUtil.isNotEmpty(body.getId()) && existing == null) {
            throw new ServiceException("用例不存在");
        }
        TestCase testCase = BeanUtil.copy(body, TestCase.class);
        testCase.setType(body.getType() == null ? TestCaseTypeEnum.FUNCTIONAL.getCode() : body.getType());
        testCase.setPriority(body.getPriority() == null ? 2 : body.getPriority());
        testCase.setStatus(body.getStatus() == null ? 1 : body.getStatus());
        boolean success = saveOrUpdate(testCase);
        if (success) {
            auditService.record("save", "testCase", testCase.getId(), existing, testCase);
        }
        return success;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteCases(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的用例");
        }
        List<TestCase> cases = listByIds(ids);
        boolean removed = removeByIds(ids);
        if (removed) {
            for (TestCase testCase : cases) {
                auditService.record("deleted", "testCase", testCase.getId(), testCase, null);
            }
        }
        return removed;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long execute(TestExecuteDTO body) {
        if (TestResultEnum.of(body.getResult()) == null) {
            throw new ServiceException("执行结果不合法");
        }
        TestCase testCase = getById(body.getCaseId());
        if (testCase == null) {
            throw new ServiceException("用例不存在");
        }
        TestExecution execution = new TestExecution();
        execution.setCaseId(body.getCaseId());
        execution.setRunId(body.getRunId());
        execution.setResult(body.getResult());
        execution.setActual(body.getActual());
        execution.setDuration(body.getDuration());
        execution.setExecutor(AuthUtil.getUserId());
        execution.setExecutedAt(new Date());
        executionMapper.insert(execution);
        auditService.record("execute", "testCase", testCase.getId(), null, execution);
        return execution.getId();
    }

    @Override
    public IPage<TestExecutionVO> executionPageList(TestExecutionQuery body) {
        var wrapper = Wrappers.<TestExecution>lambdaQuery()
                .eq(ObjUtil.isNotEmpty(body.getCaseId()), TestExecution::getCaseId, body.getCaseId())
                .eq(ObjUtil.isNotEmpty(body.getRunId()), TestExecution::getRunId, body.getRunId())
                .eq(ObjUtil.isNotEmpty(body.getResult()), TestExecution::getResult, body.getResult())
                .orderByDesc(TestExecution::getExecutedAt);
        IPage<TestExecution> page = executionMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                        body.getCurrent(), body.getSize()), wrapper);
        IPage<TestExecutionVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(execution -> {
            TestExecutionVO vo = BeanUtil.copy(execution, TestExecutionVO.class);
            TestCase testCase = getById(execution.getCaseId());
            vo.setCaseName(testCase == null ? null : testCase.getName());
            return vo;
        }).toList());
        return result;
    }

    private List<TestCaseVO> toVO(List<TestCase> cases) {
        if (CollUtil.isEmpty(cases)) {
            return List.of();
        }
        // 最近一次执行结果
        Map<Long, TestExecution> latest = new HashMap<>();
        for (TestExecution execution : executionMapper.selectList(Wrappers.<TestExecution>lambdaQuery()
                .in(TestExecution::getCaseId, cases.stream().map(TestCase::getId).toList())
                .orderByDesc(TestExecution::getExecutedAt))) {
            latest.putIfAbsent(execution.getCaseId(), execution);
        }
        return cases.stream().map(testCase -> {
            TestCaseVO vo = BeanUtil.copy(testCase, TestCaseVO.class);
            TestExecution execution = latest.get(testCase.getId());
            if (execution != null) {
                vo.setLastResult(execution.getResult());
                vo.setLastExecutedAt(execution.getExecutedAt());
            }
            return vo;
        }).toList();
    }
}
