package com.th.devops.biz.service.impl;

import com.th.common.core.exception.AuthException;
import com.th.common.security.model.AuthUser;
import com.th.common.security.utils.AuthUtil;
import com.th.devops.api.dto.EnvDTO;
import com.th.devops.api.entity.Env;
import com.th.devops.api.enums.EnvTypeEnum;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.EnvMapper;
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
    private EnvMapper envMapper;
    @Mock
    private AppEnvMapper appEnvMapper;
    @Mock
    private AuditService auditService;
    @InjectMocks
    private EnvServiceImpl service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "baseMapper", envMapper);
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

    private void mockProdEnv() {
        Env existing = new Env();
        existing.setId(1L);
        existing.setCode("prod");
        existing.setType(EnvTypeEnum.PROD.getCode());
        existing.setRequireApproval(1);
        when(envMapper.selectById(1L)).thenReturn(existing);
        when(envMapper.selectCount(any())).thenReturn(0L);
    }

    private EnvDTO dto(Integer type) {
        EnvDTO dto = new EnvDTO();
        dto.setId(1L);
        dto.setCode("prod");
        dto.setType(type);
        return dto;
    }
}
