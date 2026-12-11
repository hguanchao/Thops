package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.th.common.core.exception.ServiceException;
import com.th.devops.api.dto.TestCaseDTO;
import com.th.devops.api.dto.TestExecuteDTO;
import com.th.devops.api.entity.TestCase;
import com.th.devops.api.enums.TestResultEnum;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.TestCaseMapper;
import com.th.devops.biz.mapper.TestExecutionMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TestServiceImplTest {

    @Mock
    private TestCaseMapper caseMapper;
    @Mock
    private TestExecutionMapper executionMapper;
    @Mock
    private AuditService auditService;
    @InjectMocks
    private TestServiceImpl service;

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), TestCase.class);
    }

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "baseMapper", caseMapper);
    }

    @Test
    void duplicateCaseCodeRejected() {
        when(caseMapper.selectCount(any())).thenReturn(1L);
        TestCaseDTO body = new TestCaseDTO();
        body.setAppId(1L);
        body.setCode("TC-001");
        body.setName("用例1");
        body.setType(1);

        assertThrows(ServiceException.class, () -> service.saveCase(body));
    }

    @Test
    void invalidExecuteResultRejected() {
        TestExecuteDTO body = new TestExecuteDTO();
        body.setCaseId(1L);
        body.setResult(99);
        assertThrows(ServiceException.class, () -> service.execute(body));
    }

    @Test
    void validExecuteRecordsResult() {
        TestCase testCase = new TestCase();
        testCase.setId(1L);
        testCase.setName("用例1");
        when(caseMapper.selectById(1L)).thenReturn(testCase);
        TestExecuteDTO body = new TestExecuteDTO();
        body.setCaseId(1L);
        body.setResult(TestResultEnum.PASS.getCode());
        when(executionMapper.insert(any(com.th.devops.api.entity.TestExecution.class))).thenReturn(1);

        assertDoesNotThrow(() -> service.execute(body));
    }
}
