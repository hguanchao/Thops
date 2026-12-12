package com.th.devops.biz.executor;

import com.jcraft.jsch.ChannelExec;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.StrUtil;
import com.th.devops.api.enums.FlagEnum;
import com.th.devops.api.enums.ReleaseStrategyEnum;
import com.th.devops.api.enums.ScriptModeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * SSH 部署：多主机顺序执行，支持远程脚本路径与手动脚本
 */
@Slf4j
@Component
public class SshStepExecutor implements StepExecutor {

    @Override
    public boolean support(String plugin) {
        return "ssh-deploy".equals(plugin);
    }

    @Override
    @SuppressWarnings("unchecked")
    public StepResult execute(StepContext context) {
        SshScriptResolver.ResolvedScript resolved;
        try {
            resolved = SshScriptResolver.resolve(context);
        } catch (Exception e) {
            return StepResult.fail(1, e.getMessage(), String.join("\n", context.getLogs()));
        }
        List<Map<String, Object>> hosts = resolveHosts(context.getTargetConfig());
        if (hosts.isEmpty()) {
            return StepResult.fail(1, "SSH 目标未配置主机", String.join("\n", context.getLogs()));
        }
        String artifactPath = firstNonBlank(str(context.getTaskParams().get("artifactPath")),
                str(context.getDeployParams().get("artifactPath")));
        String targetDir = firstNonBlank(str(context.getDeployParams().get("targetDir")),
                str(context.getTaskParams().get("targetDir")));
        StringBuilder logBuilder = new StringBuilder();
        List<String> failedHosts = new ArrayList<>();
        int lastExitCode = 0;
        for (Map<String, Object> host : hosts) {
            String hostName = str(host.get("host"));
            int port = host.get("port") == null ? 22 : Integer.parseInt(str(host.get("port")));
            String scriptPath = firstNonBlank(str(host.get("scriptPath")), resolved.path());
            if (scriptPath == null) {
                scriptPath = firstNonBlank(str(context.getTargetConfig().get("defaultScriptPath")), null);
            }
            context.log("[SSH] 连接 " + hostName + ":" + port);
            Session session = null;
            try {
                session = connect(host, port);
                if (StrUtil.isNotBlank(artifactPath) && targetDir != null) {
                    upload(session, Path.of(artifactPath), targetDir, context);
                }
                ExecResult result = executeOnHost(session, context, hostName, resolved, scriptPath);
                logBuilder.append("[SSH] ").append(hostName).append('\n').append(result.output());
                context.log("[SSH] " + hostName + " 退出码=" + result.exitCode());
                if (result.exitCode() != 0) {
                    failedHosts.add(hostName + "(exit " + result.exitCode() + ")");
                    lastExitCode = result.exitCode();
                    if (!continueOnError(context, host)) {
                        return StepResult.fail(result.exitCode(),
                                "主机 " + hostName + " 部署脚本失败，退出码 " + result.exitCode(),
                                logBuilder.toString());
                    }
                }
            } catch (ServiceException e) {
                throw e;
            } catch (Exception e) {
                failedHosts.add(hostName);
                lastExitCode = 1;
                logBuilder.append("[SSH] ").append(hostName).append(" 失败：").append(e.getMessage()).append('\n');
                if (!continueOnError(context, host)) {
                    return StepResult.fail(1, "主机 " + hostName + " 连接或执行失败：" + e.getMessage(),
                            logBuilder.toString());
                }
            } finally {
                if (session != null) {
                    session.disconnect();
                }
            }
        }
        if (!failedHosts.isEmpty()) {
            return StepResult.fail(lastExitCode, "以下主机部署失败：" + String.join("、", failedHosts),
                    logBuilder.toString());
        }
        return StepResult.success(logBuilder.toString());
    }

    private ExecResult executeOnHost(Session session, StepContext context, String hostName,
                                     SshScriptResolver.ResolvedScript resolved, String scriptPath) throws Exception {
        String nonce = hostName.replaceAll("[^A-Za-z0-9]", "_") + "-" + System.nanoTime();
        String envFile = "/tmp/thops-env-" + nonce + ".sh";
        String inlineFile = "/tmp/thops-deploy-" + nonce + ".sh";
        boolean inline = !ScriptModeEnum.REMOTE_PATH.getCode().equals(resolved.mode());
        try {
            uploadText(session, envFile, envFile(context, hostName));
            if (inline) {
                uploadText(session, inlineFile, resolved.script());
            } else {
                ExecResult check = exec(session, "test -f " + quote(scriptPath));
                if (check.exitCode() != 0) {
                    return new ExecResult(2, "远程脚本不存在：" + scriptPath);
                }
                ExecResult syntax = exec(session, resolved.shell() + " -n " + quote(scriptPath));
                if (syntax.exitCode() != 0) {
                    return new ExecResult(syntax.exitCode(), "远程脚本语法检查失败：\n" + syntax.output());
                }
            }
            String target = inline ? inlineFile : scriptPath;
            String command = ". " + quote(envFile) + "; " + resolved.shell() + " " + quote(target)
                    + "; rc=$?; rm -f " + quote(envFile) + (inline ? " " + quote(inlineFile) : "")
                    + "; exit $rc";
            return exec(session, command);
        } finally {
            try {
                exec(session, "rm -f " + quote(envFile) + (inline ? " " + quote(inlineFile) : ""));
            } catch (Exception ignored) {
                // 临时文件清理失败不影响部署结果
            }
        }
    }

    private String envFile(StepContext context, String hostName) {
        StringBuilder builder = new StringBuilder();
        builder.append("export THOPS_HOST=").append(quote(hostName)).append('\n');
        if (context.getRunId() != null) {
            builder.append("export THOPS_RUN_ID=").append(context.getRunId()).append('\n');
        }
        if (context.getReleaseId() != null) {
            builder.append("export THOPS_RELEASE_ID=").append(context.getReleaseId()).append('\n');
        }
        if (context.getImage() != null) {
            builder.append("export THOPS_IMAGE=").append(quote(context.getImage())).append('\n');
        }
        if (context.getTag() != null) {
            builder.append("export THOPS_TAG=").append(quote(context.getTag())).append('\n');
        }
        if (context.getStrategy() != null) {
            builder.append("export THOPS_STRATEGY=").append(context.getStrategy()).append('\n');
        }
        if (ReleaseStrategyEnum.CANARY.getCode().equals(context.getStrategy())) {
            // 灰度批次由部署参数 canaryBatch 提供，供远程脚本分批放量
            Object batch = context.getDeployParams().get("canaryBatch");
            if (batch != null) {
                builder.append("export THOPS_DEPLOY_BATCH=").append(quote(String.valueOf(batch))).append('\n');
            }
        }
        for (Map.Entry<String, String> entry : context.getEnvVars().entrySet()) {
            if (validEnvKey(entry.getKey())) {
                builder.append("export ").append(entry.getKey()).append('=')
                        .append(quote(entry.getValue())).append('\n');
            }
        }
        return builder.toString();
    }

    private boolean validEnvKey(String key) {
        return key != null && key.matches("[A-Za-z_][A-Za-z0-9_]*");
    }

    private boolean continueOnError(StepContext context, Map<String, Object> host) {
        if (FlagEnum.YES.getCode().equals(context.getContinueOnError())) {
            return true;
        }
        Object value = host.get("continueOnError");
        return Boolean.TRUE.equals(value) || "true".equalsIgnoreCase(str(value));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> resolveHosts(Map<String, Object> config) {
        List<Map<String, Object>> result = new ArrayList<>();
        Object hosts = config.get("hosts");
        if (hosts instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    Map<String, Object> merged = new HashMap<>(config);
                    merged.putAll((Map<String, Object>) map);
                    merged.remove("hosts");
                    result.add(merged);
                }
            }
        } else if (StrUtil.isNotBlank(str(config.get("host")))) {
            result.add(config);
        }
        return result;
    }

    private Session connect(Map<String, Object> host, int port) throws Exception {
        JSch jsch = new JSch();
        String privateKey = str(host.get("privateKey"));
        String passphrase = str(host.get("passphrase"));
        if (StrUtil.isNotBlank(privateKey)) {
            if (privateKey.contains("BEGIN")) {
                jsch.addIdentity("thops-key", privateKey.getBytes(StandardCharsets.UTF_8), null,
                        StrUtil.isBlank(passphrase) ? null : passphrase.getBytes(StandardCharsets.UTF_8));
            } else {
                jsch.addIdentity(privateKey, StrUtil.isBlank(passphrase) ? null : passphrase);
            }
        }
        Session session = jsch.getSession(str(host.get("username")), str(host.get("host")), port);
        if (StrUtil.isNotBlank(privateKey)) {
            // 私钥认证
        } else {
            session.setPassword(str(host.get("password")));
        }
        Properties config = new Properties();
        config.put("StrictHostKeyChecking", "no");
        session.setConfig(config);
        session.setTimeout(10000);
        session.connect(10000);
        return session;
    }

    private void upload(Session session, Path file, String targetDir, StepContext context) throws Exception {
        if (!Files.exists(file)) {
            throw new ServiceException("待上传文件不存在：" + file);
        }
        context.log("[SSH] 上传 " + file.getFileName() + " 到 " + targetDir);
        ChannelSftp sftp = (ChannelSftp) session.openChannel("sftp");
        sftp.connect(10000);
        try {
            sftp.mkdir(targetDir);
        } catch (Exception ignored) {
            // 目录已存在时忽略
        }
        sftp.put(file.toString(), targetDir + "/" + file.getFileName());
        sftp.disconnect();
    }

    private void uploadText(Session session, String remotePath, String content) throws Exception {
        ChannelSftp sftp = (ChannelSftp) session.openChannel("sftp");
        sftp.connect(10000);
        try (ByteArrayInputStream input = new ByteArrayInputStream(
                (content == null ? "" : content).getBytes(StandardCharsets.UTF_8))) {
            sftp.put(input, remotePath);
            sftp.chmod(600, remotePath);
        }
    }

    private ExecResult exec(Session session, String script) throws Exception {
        ChannelExec channel = (ChannelExec) session.openChannel("exec");
        channel.setCommand("bash -s");
        ByteArrayOutputStream stderr = new ByteArrayOutputStream();
        channel.setErrStream(stderr);
        try (OutputStream stdin = channel.getOutputStream()) {
            channel.connect(10000);
            stdin.write(script.getBytes(StandardCharsets.UTF_8));
            stdin.flush();
        }
        ByteArrayOutputStream stdout = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = channel.getInputStream().read(buffer)) != -1) {
            stdout.write(buffer, 0, read);
        }
        while (!channel.isClosed()) {
            Thread.sleep(100);
        }
        int exitCode = channel.getExitStatus();
        channel.disconnect();
        String output = stdout.toString(StandardCharsets.UTF_8)
                + (stderr.size() > 0 ? "\n[stderr]\n" + stderr.toString(StandardCharsets.UTF_8) : "");
        return new ExecResult(exitCode, output);
    }

    private String quote(String value) {
        return "'" + (value == null ? "" : value.replace("'", "'\\''")) + "'";
    }

    private String firstNonBlank(String first, String second) {
        return StrUtil.isNotBlank(first) ? first : second;
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private record ExecResult(int exitCode, String output) {
    }
}
