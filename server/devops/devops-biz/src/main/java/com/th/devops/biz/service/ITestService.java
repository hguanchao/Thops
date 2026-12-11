package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.devops.api.dto.TestCaseDTO;
import com.th.devops.api.dto.TestExecuteDTO;
import com.th.devops.api.dto.query.TestCaseQuery;
import com.th.devops.api.dto.query.TestExecutionQuery;
import com.th.devops.api.vo.TestCaseVO;
import com.th.devops.api.vo.TestExecutionVO;

import java.util.List;

/**
 * 测试管理服务
 */
public interface ITestService {

    IPage<TestCaseVO> casePageList(TestCaseQuery query);

    List<TestCaseVO> listCases(Long appId);

    boolean saveCase(TestCaseDTO body);

    boolean deleteCases(List<Long> ids);

    Long execute(TestExecuteDTO body);

    IPage<TestExecutionVO> executionPageList(TestExecutionQuery query);
}
