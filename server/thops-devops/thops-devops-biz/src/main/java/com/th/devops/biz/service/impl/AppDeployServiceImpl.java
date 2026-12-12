package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.jdbc.provider.Page;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.dto.AppDeployDTO;
import com.th.devops.api.dto.query.AppDeployQuery;
import com.th.devops.api.entity.AppDeploy;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.enums.DeployTypeEnum;
import com.th.devops.api.enums.ScriptModeEnum;
import com.th.devops.api.vo.AppDeployVO;
import com.th.devops.api.vo.ConnectTestVO;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.AppDeployMapper;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.service.IAppDeployService;
import com.th.devops.biz.util.DeployConfigUtil;
import com.th.devops.biz.util.KubeConfigUtil;
import com.th.devops.biz.util.MaskUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 应用部署服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppDeployServiceImpl extends ServiceImpl<AppDeployMapper, AppDeploy>
        implements IAppDeployService {

    private final AppEnvMapper appEnvMapper;
    private final CipherTemplate cipherTemplate;
    private final AuditService auditService;

    @Override
    public IPage<AppDeployVO> pageList(AppDeployQuery body) {
        IPage<AppDeploy> page = page(Page.create(body), Wrappers.<AppDeploy>lambdaQuery()
                .eq(ObjUtil.isNotEmpty(body.getEnvId()), AppDeploy::getEnvId, body.getEnvId())
                .like(StrUtil.isNotBlank(body.getName()), AppDeploy::getName, body.getName())
                .orderByAsc(AppDeploy::getCreateTime));
        IPage<AppDeployVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        if (CollUtil.isEmpty(page.getRecords())) {
            result.setRecords(List.of());
            return result;
        }
        Map<Long, AppEnv> envs = appEnvMapper.selectBatchIds(page.getRecords().stream()
                        .map(AppDeploy::getEnvId).distinct().toList())
                .stream().collect(Collectors.toMap(AppEnv::getId, Function.identity()));
        result.setRecords(page.getRecords().stream()
                .map(item -> toVO(item, envs.get(item.getEnvId()))).toList());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(AppDeployDTO body) {
        AppEnv env = appEnvMapper.selectById(body.getEnvId());
        if (env == null) {
            throw new ServiceException("环境不存在");
        }
        DeployTypeEnum type = DeployTypeEnum.of(env.getDeployType());
        if (type == null) {
            throw new ServiceException("环境未配置部署方式");
        }
        AppDeploy existing = ObjUtil.isEmpty(body.getId()) ? null : getById(body.getId());
        if (ObjUtil.isNotEmpty(body.getId()) && existing == null) {
            throw new ServiceException("部署不存在");
        }
        if (existing != null && !existing.getEnvId().equals(body.getEnvId())) {
            throw new ServiceException("部署不能变更所属环境");
        }
        long count = count(Wrappers.<AppDeploy>lambdaQuery().eq(AppDeploy::getEnvId, body.getEnvId())
                .eq(AppDeploy::getName, body.getName())
                .ne(ObjUtil.isNotEmpty(body.getId()), AppDeploy::getId, body.getId()));
        if (count > 0) {
            throw new ServiceException("部署名称[" + body.getName() + "]已存在");
        }
        Map<String, Object> oldCredential = existing == null ? Map.of() : decryptCredential(existing);
        Map<String, Object> credential = body.getCredential();
        if ((credential == null || credential.isEmpty()) && existing != null) {
            // 编辑时未传凭据表示沿用原凭据
            credential = oldCredential;
        } else {
            credential = mergeSecrets(type, credential == null ? new HashMap<>() : new HashMap<>(credential),
                    oldCredential);
        }
        String host = StrUtil.isBlank(body.getHost()) ? null : body.getHost().trim();
        String username = StrUtil.isBlank(body.getUsername()) ? null : body.getUsername().trim();
        validateConnection(type, host, username, credential);
        Map<String, Object> params = body.getDeployParams() == null ? Map.of() : body.getDeployParams();
        validateParams(type, params);
        int scriptMode = body.getScriptMode() == null ? ScriptModeEnum.TASK.getCode() : body.getScriptMode();
        if (ScriptModeEnum.of(scriptMode) == null) {
            throw new ServiceException("脚本来源不合法");
        }
        String shell = StrUtil.isBlank(body.getScriptShell()) ? "bash" : body.getScriptShell().trim();
        if (!"bash".equals(shell) && !"sh".equals(shell)) {
            throw new ServiceException("脚本解释器只支持 bash 或 sh");
        }
        String scriptCipher = existing == null ? null : existing.getScriptCipher();
        if (scriptMode == ScriptModeEnum.REMOTE_PATH.getCode()) {
            if (StrUtil.isBlank(body.getScriptPath())) {
                throw new ServiceException("远程脚本路径不能为空");
            }
            scriptCipher = null;
        } else if (scriptMode == ScriptModeEnum.INLINE.getCode()) {
            if (StrUtil.isNotBlank(body.getScript())) {
                scriptCipher = cipherTemplate.encrypt(body.getScript());
            } else if (StrUtil.isBlank(scriptCipher)) {
                throw new ServiceException("手动脚本内容不能为空");
            }
        } else {
            scriptCipher = null;
        }
        AppDeploy deploy = existing == null ? new AppDeploy() : existing;
        deploy.setEnvId(body.getEnvId());
        deploy.setName(body.getName().trim());
        deploy.setHost(host);
        deploy.setPort(type == DeployTypeEnum.SSH ? body.getPort() : null);
        deploy.setUsername(type == DeployTypeEnum.SSH ? username : null);
        deploy.setCredentialCipher(credential.isEmpty() ? null : cipherTemplate.encrypt(JsonUtil.toJson(credential)));
        deploy.setDeployParams(JsonUtil.toJson(params));
        deploy.setScriptMode(scriptMode);
        deploy.setScriptPath(scriptMode == ScriptModeEnum.REMOTE_PATH.getCode() ? body.getScriptPath().trim() : null);
        deploy.setScriptCipher(scriptCipher);
        deploy.setScriptShell(shell);
        deploy.setContinueOnError(body.getContinueOnError() == null ? 0 : body.getContinueOnError());
        boolean isSuccess = saveOrUpdate(deploy);
        if (isSuccess) {
            Object before = existing == null ? null : snapshot(existing);
            auditService.record("save", "appDeploy", deploy.getId(), before, snapshot(deploy));
        }
        return isSuccess;
    }

    @Override
    public AppDeployVO detail(Long id) {
        AppDeploy deploy = getById(id);
        if (deploy == null) {
            throw new ServiceException("部署不存在");
        }
        return toVO(deploy, appEnvMapper.selectById(deploy.getEnvId()));
    }

    @Override
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的部署");
        }
        List<AppDeploy> deploys = listByIds(ids);
        boolean removed = removeByIds(ids);
        if (removed) {
            for (AppDeploy deploy : deploys) {
                auditService.record("deleted", "appDeploy", deploy.getId(), snapshot(deploy), null);
            }
        }
        return removed;
    }

    @Override
    public ConnectTestVO test(Long id) {
        AppDeploy deploy = getById(id);
        if (deploy == null) {
            throw new ServiceException("部署不存在");
        }
        AppEnv env = appEnvMapper.selectById(deploy.getEnvId());
        if (env == null) {
            throw new ServiceException("环境不存在");
        }
        DeployTypeEnum type = DeployTypeEnum.of(env.getDeployType());
        if (type == null) {
            throw new ServiceException("环境未配置部署方式");
        }
        Map<String, Object> config = targetConfig(deploy);
        long start = System.currentTimeMillis();
        ConnectTestVO vo = new ConnectTestVO();
        try {
            switch (type) {
                case SSH -> probeSsh(config);
                case DOCKER -> {
                    String host = String.valueOf(config.get("host"));
                    if (host.startsWith("unix://")) {
                        Path socket = Path.of(host.substring("unix://".length()));
                        if (!Files.exists(socket)) {
                            throw new ServiceException("Docker socket 不存在：" + socket);
                        }
                    } else {
                        URI uri = URI.create(host);
                        probeTcp(uri.getHost(), uri.getPort() > 0 ? uri.getPort() : 2375);
                    }
                }
                case K8S -> {
                    Path kubeconfig = KubeConfigUtil.write(config);
                    if (kubeconfig == null) {
                        throw new ServiceException("kubeconfig 或 inCluster 未配置");
                    }
                    try {
                        probeKubectl(kubeconfig);
                    } finally {
                        Files.deleteIfExists(kubeconfig);
                    }
                }
            }
            vo.setPassed(true);
            vo.setMessage("连接成功");
        } catch (Exception e) {
            vo.setPassed(false);
            vo.setMessage(e.getMessage());
        }
        vo.setLatencyMs(System.currentTimeMillis() - start);
        return vo;
    }

    @Override
    public List<AppDeploy> listByAppEnv(Long appId, Long envId) {
        AppEnv env = appEnvMapper.selectById(envId);
        if (env == null || !env.getAppId().equals(appId)) {
            throw new ServiceException("环境不属于该应用");
        }
        return list(Wrappers.<AppDeploy>lambdaQuery()
                .eq(AppDeploy::getEnvId, envId).orderByAsc(AppDeploy::getCreateTime));
    }

    @Override
    public Map<String, Object> targetConfig(AppDeploy deploy) {
        return DeployConfigUtil.targetConfig(deploy.getHost(), deploy.getPort(), deploy.getUsername(),
                decryptCredential(deploy));
    }

    /**
     * 解密凭据，仅内部使用
     *
     * @param deploy 部署
     * @return 凭据
     */
    private Map<String, Object> decryptCredential(AppDeploy deploy) {
        if (deploy == null || StrUtil.isBlank(deploy.getCredentialCipher())) {
            return Map.of();
        }
        return parseMap(cipherTemplate.decrypt(deploy.getCredentialCipher()));
    }

    private void validateConnection(DeployTypeEnum type, String host, String username,
                                    Map<String, Object> credential) {
        switch (type) {
            case SSH -> {
                require(host, "SSH 部署需要主机地址");
                require(username, "SSH 部署需要登录用户名");
                if (StrUtil.isBlank(str(credential.get("password"))) && StrUtil.isBlank(str(credential.get("privateKey")))) {
                    throw new ServiceException("SSH 部署需要密码或私钥");
                }
            }
            case DOCKER -> require(host, "Docker 部署需要主机地址");
            case K8S -> {
                if (StrUtil.isBlank(str(credential.get("kubeconfig"))) && !KubeConfigUtil.inCluster(credential)) {
                    throw new ServiceException("K8s 部署需要 kubeconfig 或 inCluster=true");
                }
            }
        }
    }

    private void validateParams(DeployTypeEnum type, Map<String, Object> params) {
        switch (type) {
            case SSH -> requireParam(params, "targetDir", "SSH 部署需要目标目录");
            case DOCKER -> requireParam(params, "container", "Docker 部署需要容器名");
            case K8S -> {
                requireParam(params, "namespace", "K8s 部署需要命名空间");
                requireParam(params, "workload", "K8s 部署需要工作负载名");
                requireParam(params, "container", "K8s 部署需要容器名");
            }
        }
    }

    private void require(String value, String message) {
        if (StrUtil.isBlank(value)) {
            throw new ServiceException(message);
        }
    }

    private void requireParam(Map<String, Object> params, String key, String message) {
        Object value = params.get(key);
        if (value == null || StrUtil.isBlank(String.valueOf(value))) {
            throw new ServiceException(message);
        }
    }

    /**
     * 掩码回显后敏感字段留空，编辑时沿用原凭据
     */
    private Map<String, Object> mergeSecrets(DeployTypeEnum type, Map<String, Object> credential,
                                             Map<String, Object> existing) {
        List<String> keys = switch (type) {
            case SSH -> List.of("password", "privateKey", "passphrase");
            case DOCKER -> List.of("certPath");
            case K8S -> List.of("kubeconfig");
        };
        for (String key : keys) {
            if (isMaskedOrBlank(credential.get(key))) {
                credential.put(key, existing.get(key));
            }
        }
        return credential;
    }

    private boolean isMaskedOrBlank(Object value) {
        String text = str(value);
        return StrUtil.isBlank(text) || text.contains("******");
    }

    private void probeSsh(Map<String, Object> config) throws Exception {
        com.jcraft.jsch.JSch jsch = new com.jcraft.jsch.JSch();
        String privateKey = str(config.get("privateKey"));
        String passphrase = str(config.get("passphrase"));
        if (StrUtil.isNotBlank(privateKey)) {
            if (privateKey.contains("BEGIN")) {
                jsch.addIdentity("thops-key", privateKey.getBytes(StandardCharsets.UTF_8), null,
                        StrUtil.isBlank(passphrase) ? null : passphrase.getBytes(StandardCharsets.UTF_8));
            } else {
                jsch.addIdentity(privateKey, StrUtil.isBlank(passphrase) ? null : passphrase);
            }
        }
        int port = config.get("port") == null ? 22 : Integer.parseInt(str(config.get("port")));
        com.jcraft.jsch.Session session = jsch.getSession(str(config.get("username")), str(config.get("host")), port);
        if (StrUtil.isBlank(privateKey)) {
            session.setPassword(str(config.get("password")));
        }
        java.util.Properties sshConfig = new java.util.Properties();
        sshConfig.put("StrictHostKeyChecking", "no");
        session.setConfig(sshConfig);
        session.setTimeout(5000);
        try {
            session.connect(5000);
        } finally {
            session.disconnect();
        }
    }

    private void probeKubectl(Path kubeconfig) throws Exception {
        try {
            com.th.devops.biz.util.ProcessUtil.Result result = com.th.devops.biz.util.ProcessUtil.run(
                    List.of("kubectl", "--kubeconfig", kubeconfig.toString(), "cluster-info"), null, 10);
            if (!result.success()) {
                throw new ServiceException("kubectl 连接失败：" + result.output());
            }
        } catch (java.io.IOException e) {
            throw new ServiceException("kubectl 不可用：" + e.getMessage());
        }
    }

    private void probeTcp(String host, int port) throws Exception {
        if (StrUtil.isBlank(host)) {
            throw new ServiceException("主机地址为空");
        }
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 5000);
        }
    }

    private AppDeployVO toVO(AppDeploy deploy, AppEnv env) {
        AppDeployVO vo = new AppDeployVO();
        vo.setId(deploy.getId());
        vo.setEnvId(deploy.getEnvId());
        vo.setDeployType(env == null ? null : env.getDeployType());
        vo.setName(deploy.getName());
        vo.setHost(deploy.getHost());
        vo.setPort(deploy.getPort());
        vo.setUsername(deploy.getUsername());
        vo.setCredential(MaskUtil.maskConfig(decryptCredential(deploy)));
        vo.setDeployParams(parseMap(deploy.getDeployParams()));
        vo.setScriptMode(deploy.getScriptMode());
        vo.setScriptPath(deploy.getScriptPath());
        vo.setScriptConfigured(StrUtil.isNotBlank(deploy.getScriptCipher()));
        vo.setScriptShell(deploy.getScriptShell());
        vo.setContinueOnError(deploy.getContinueOnError());
        vo.setCreateTime(deploy.getCreateTime());
        return vo;
    }

    private Map<String, Object> snapshot(AppDeploy deploy) {
        Map<String, Object> value = new HashMap<>();
        value.put("envId", deploy.getEnvId());
        value.put("name", deploy.getName());
        value.put("host", deploy.getHost());
        value.put("port", deploy.getPort());
        value.put("username", deploy.getUsername());
        value.put("credential", MaskUtil.maskConfig(decryptCredential(deploy)));
        value.put("deployParams", parseMap(deploy.getDeployParams()));
        return value;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseMap(String json) {
        if (StrUtil.isBlank(json)) {
            return new HashMap<>();
        }
        Map<String, Object> map = JsonUtil.toBean(json, Map.class);
        return map == null ? new HashMap<>() : map;
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
