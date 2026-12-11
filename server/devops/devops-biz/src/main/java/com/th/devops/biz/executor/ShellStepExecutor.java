package com.th.devops.biz.executor;

import com.th.common.core.utils.StrUtil;
import com.th.devops.biz.util.ProcessUtil;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 平台 Shell 任务
 */
@Component
public class ShellStepExecutor implements StepExecutor {

    @Override
    public boolean support(String plugin) {
        return "shell".equals(plugin);
    }

    @Override
    public StepResult execute(StepContext context) {
        String script = str(context.getTaskParams().get("script"));
        if (StrUtil.isBlank(script)) {
            return StepResult.fail(1, "Shell 任务缺少 script", null);
        }
        boolean windows = System.getProperty("os.name").toLowerCase().contains("win");
        List<String> command = windows ? List.of("cmd.exe", "/c", script) : List.of("bash", "-lc", script);
        try {
            ProcessUtil.Result result = ProcessUtil.run(command, null, 600);
            context.log(result.output());
            if (!result.success()) {
                return StepResult.fail(result.exitCode(), "脚本失败，退出码 " + result.exitCode(), result.output());
            }
            return StepResult.success(result.output());
        } catch (Exception e) {
            return StepResult.fail(1, "脚本执行失败：" + e.getMessage(), null);
        }
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
