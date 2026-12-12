package com.th.devops.biz.service.impl;

import com.th.common.core.exception.ServiceException;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.dto.AppDeployDTO;
import com.th.devops.api.entity.AppDeploy;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.enums.DeployTypeEnum;
import com.th.devops.api.enums.ScriptModeEnum;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.AppDeployMapper;
import com.th.devops.biz.mapper.AppEnvMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppDeployServiceImplTest {

    @Mock
    private AppDeployMapper appDeployMapper;
    @Mock
    private AppEnvMapper appEnvMapper;
    @Mock
    private CipherTemplate cipherTemplate;
    @Mock
    private AuditService auditService;
    @InjectMocks
    private AppDeployServiceImpl service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "baseMapper", appDeployMapper);
    }

    @Test
    void sshDeployRequiresUsername() {
        when(appEnvMapper.selectById(1L)).thenReturn(env(DeployTypeEnum.SSH.getCode()));
        AppDeployDTO dto = dto();
        dto.setHost("192.168.10.1");
        dto.setCredential(Map.of("password", "secret"));
        assertThrows(ServiceException.class, () -> service.save(dto));
    }

    @Test
    void sshDeployRequiresTargetDir() {
        when(appEnvMapper.selectById(1L)).thenReturn(env(DeployTypeEnum.SSH.getCode()));
        AppDeployDTO dto = dto();
        dto.setHost("192.168.10.1");
        dto.setUsername("root");
        dto.setCredential(Map.of("password", "secret"));
        assertThrows(ServiceException.class, () -> service.save(dto));
    }

    @Test
    void deployNameMustBeUniqueInEnv() {
        when(appEnvMapper.selectById(1L)).thenReturn(env(DeployTypeEnum.SSH.getCode()));
        when(appDeployMapper.selectCount(any())).thenReturn(1L);
        assertThrows(ServiceException.class, () -> service.save(dto()));
    }

    @Test
    void maskedSecretKeepsExistingCredential() {
        AppEnv env = env(DeployTypeEnum.SSH.getCode());
        when(appEnvMapper.selectById(1L)).thenReturn(env);
        AppDeploy existing = new AppDeploy();
        existing.setId(9L);
        existing.setEnvId(1L);
        existing.setName("web-01");
        existing.setCredentialCipher("old-cipher");
        existing.setScriptMode(ScriptModeEnum.TASK.getCode());
        when(appDeployMapper.selectById(9L)).thenReturn(existing);
        when(appDeployMapper.selectCount(any())).thenReturn(0L);
        when(cipherTemplate.decrypt("old-cipher")).thenReturn("{\"password\":\"secret\"}");
        when(cipherTemplate.encrypt(any())).thenReturn("new-cipher");

        AppDeployDTO dto = dto();
        dto.setId(9L);
        dto.setHost("192.168.10.1");
        dto.setUsername("root");
        dto.setCredential(Map.of("password", "******"));
        dto.setDeployParams(Map.of("targetDir", "/opt/app"));
        service.save(dto);

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(cipherTemplate).encrypt(captor.capture());
        assertTrue(captor.getValue().contains("\"secret\""));
    }

    private AppEnv env(Integer deployType) {
        AppEnv env = new AppEnv();
        env.setId(1L);
        env.setAppId(1L);
        env.setDeployType(deployType);
        return env;
    }

    private AppDeployDTO dto() {
        AppDeployDTO dto = new AppDeployDTO();
        dto.setEnvId(1L);
        dto.setName("web-01");
        dto.setScriptMode(ScriptModeEnum.TASK.getCode());
        return dto;
    }
}
