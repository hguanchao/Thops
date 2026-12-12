package com.th.devops.biz.service.impl;

import com.th.common.core.exception.AuthException;
import com.th.common.core.exception.ServiceException;
import com.th.common.security.model.AuthUser;
import com.th.common.security.utils.AuthUtil;
import com.th.devops.api.dto.EnvDTO;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.enums.DeployTypeEnum;
import com.th.devops.api.enums.EnvTypeEnum;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.AppDeployMapper;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.EnvVariableMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnvServiceImplTest {

    @Mock
    private AppEnvMapper appEnvMapper;
    @Mock
    private AppMapper appMapper;
    @Mock
    private AppDeployMapper appDeployMapper;
    @Mock
    private EnvVariableMapper envVariableMapper;
    @Mock
    private AuditService auditService;
    @InjectMocks
    private EnvServiceImpl service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "baseMapper", appEnvMapper);
    }

    @Test
    void prodCannotBeDowngradedWithoutPolicy() {
        mockProdEnv();
        EnvDTO dto = dto(EnvTypeEnum.DEV.getCode());
        try (MockedStatic<AuthUtil> auth = mockStatic(AuthUtil.class)) {
            auth.when(AuthUtil::getUser).thenReturn(null);
            assertThrows(AuthException.class, () -> service.save(dto));
        }
    }

    @Test
    void prodCanBeDowngradedBySuperAdmin() {
        mockProdEnv();
        EnvDTO dto = dto(EnvTypeEnum.STAGING.getCode());
        AuthUser admin = new AuthUser();
        admin.setIsSuper(1);
        try (MockedStatic<AuthUtil> auth = mockStatic(AuthUtil.class)) {
            auth.when(AuthUtil::getUser).thenReturn(admin);
            assertDoesNotThrow(() -> service.save(dto));
        }
    }

    @Test
    void envCodeMustBeUniqueInApp() {
        when(appMapper.selectById(1L)).thenReturn(app());
        when(appEnvMapper.selectCount(any())).thenReturn(1L);
        EnvDTO dto = dto(EnvTypeEnum.DEV.getCode());
        dto.setId(null);
        assertThrows(ServiceException.class, () -> service.save(dto));
    }

    @Test
    void deployTypeCannotChangeWhenDeploysExist() {
        when(appMapper.selectById(1L)).thenReturn(app());
        when(appEnvMapper.selectById(1L)).thenReturn(env(EnvTypeEnum.DEV.getCode()));
        when(appEnvMapper.selectCount(any())).thenReturn(0L);
        when(appDeployMapper.selectCount(any())).thenReturn(1L);
        EnvDTO dto = dto(EnvTypeEnum.DEV.getCode());
        dto.setDeployType(DeployTypeEnum.K8S.getCode());
        assertThrows(ServiceException.class, () -> service.save(dto));
    }

    private void mockProdEnv() {
        when(appMapper.selectById(1L)).thenReturn(app());
        when(appEnvMapper.selectById(1L)).thenReturn(env(EnvTypeEnum.PROD.getCode()));
        when(appEnvMapper.selectCount(any())).thenReturn(0L);
    }

    private App app() {
        App app = new App();
        app.setId(1L);
        app.setCode("demo");
        return app;
    }

    private AppEnv env(Integer type) {
        AppEnv env = new AppEnv();
        env.setId(1L);
        env.setAppId(1L);
        env.setCode("prod");
        env.setType(type);
        env.setDeployType(DeployTypeEnum.SSH.getCode());
        env.setRequireApproval(1);
        return env;
    }

    private EnvDTO dto(Integer type) {
        EnvDTO dto = new EnvDTO();
        dto.setId(1L);
        dto.setAppId(1L);
        dto.setCode("prod");
        dto.setName("生产");
        dto.setType(type);
        dto.setDeployType(DeployTypeEnum.SSH.getCode());
        return dto;
    }
}
