package com.th.devops.biz.executor;

import com.th.common.core.utils.StrUtil;
import com.th.devops.biz.util.ProcessUtil;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Docker 部署：pull → rm -f → run -d
 */
@Component
public class DockerStepExecutor implements StepExecutor {

    @Override
    public boolean support(String plugin) {
        return "docker-deploy".equals(plugin);
    }

    @Override
    @SuppressWarnings("unchecked")
    public StepResult execute(StepContext context) {
        String container = firstNonBlank(str(context.getTaskParams().get("container")),
                str(context.getDeployParams().get("container")));
        if (StrUtil.isBlank(container)) {
            return StepResult.fail(1, "Docker 部署缺少 container 参数", null);
        }
        if (StrUtil.isBlank(context.getImage()) || StrUtil.isBlank(context.getTag())) {
            return StepResult.fail(1, "Docker 部署缺少镜像信息", null);
        }
        String image = context.getImage() + ":" + context.getTag();
        Map<String, String> env = new HashMap<>();
        String host = str(context.getTargetConfig().get("host"));
        if (StrUtil.isNotBlank(host)) {
            env.put("DOCKER_HOST", host.startsWith("tcp://") || host.startsWith("unix://")
                    ? host : "tcp://" + host);
        }
        if (context.getTargetConfig().get("certPath") != null) {
            env.put("DOCKER_CERT_PATH", str(context.getTargetConfig().get("certPath")));
            env.put("DOCKER_TLS_VERIFY", "1");
        }
        StringBuilder log = new StringBuilder();
        StepResult pull = run(context, List.of("docker", "pull", image), env, log);
        if (!pull.isSuccess()) {
            return pull;
        }
        Map<String, Object> extra = context.getTaskParams().isEmpty()
                ? context.getDeployParams() : context.getTaskParams();
        List<String> runCommand = new ArrayList<>(List.of("docker", "run", "-d", "--name", container));
        String ports = str(extra.get("ports"));
        if (StrUtil.isNotBlank(ports)) {
            runCommand.add("-p");
            runCommand.add(ports);
        }
        String volume = str(extra.get("volume"));
        if (StrUtil.isNotBlank(volume)) {
            runCommand.add("-v");
            runCommand.add(volume);
        }
        for (Map.Entry<String, String> entry : context.getEnvVars().entrySet()) {
            runCommand.add("-e");
            runCommand.add(entry.getKey() + "=" + entry.getValue());
        }
        Object envParams = extra.get("env");
        if (envParams instanceof Map<?, ?> envMap) {
            for (Map.Entry<?, ?> entry : envMap.entrySet()) {
                runCommand.add("-e");
                runCommand.add(entry.getKey() + "=" + entry.getValue());
            }
        }
        runCommand.add(image);
        if (Integer.valueOf(2).equals(context.getStrategy())) {
            // 重启策略：直接删除旧容器后启动新容器
            context.log("[Docker] 重启策略：删除旧容器 " + container);
            run(context, List.of("docker", "rm", "-f", container), env, log);
            return run(context, runCommand, env, log);
        }
        // 滚动策略：保留旧容器作为失败回退点
        String backup = container + "-prev-" + (context.getRunId() != null
                ? context.getRunId() : context.getReleaseId());
        run(context, List.of("docker", "stop", container), env, log);
        boolean backupReady = run(context, List.of("docker", "rename", container, backup), env, log).isSuccess();
        StepResult runResult = run(context, runCommand, env, log);
        if (!runResult.isSuccess()) {
            run(context, List.of("docker", "rm", "-f", container), env, log);
            if (backupReady) {
                context.log("[Docker] 新容器启动失败，回退旧容器 " + backup);
                run(context, List.of("docker", "rename", backup, container), env, log);
                run(context, List.of("docker", "start", container), env, log);
            }
            return runResult;
        }
        if (backupReady) {
            run(context, List.of("docker", "rm", "-f", backup), env, log);
        }
        return runResult;
    }

    private StepResult run(StepContext context, List<String> command, Map<String, String> env, StringBuilder log) {
        try {
            context.log("[Docker] " + String.join(" ", command));
            ProcessUtil.Result result = ProcessUtil.run(command, env, 600);
            log.append(result.output());
            if (!result.success()) {
                return StepResult.fail(result.exitCode(), "Docker 命令失败，退出码 " + result.exitCode(),
                        log.toString());
            }
            return StepResult.success(log.toString());
        } catch (Exception e) {
            return StepResult.fail(1, "Docker 命令执行失败：" + e.getMessage(), log.toString());
        }
    }

    private String firstNonBlank(String first, String second) {
        return StrUtil.isNotBlank(first) ? first : second;
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
