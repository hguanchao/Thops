package com.th.devops.biz.executor;

import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.StrUtil;
import com.th.devops.api.enums.ScriptModeEnum;

/**
 * SSH 部署脚本来源解析
 */
public final class SshScriptResolver {

    private SshScriptResolver() {
    }

    /**
     * 解析脚本，优先级：应用环境配置 > 流水线任务参数 > 旧 deployParams.script
     *
     * @param context 执行上下文
     * @return 脚本
     */
    public static ResolvedScript resolve(StepContext context) {
        String shell = StrUtil.isBlank(context.getScriptShell()) ? "bash" : context.getScriptShell();
        int mode = context.getScriptMode() == null ? ScriptModeEnum.TASK.getCode() : context.getScriptMode();
        if (ScriptModeEnum.REMOTE_PATH.getCode().equals(mode)) {
            if (StrUtil.isBlank(context.getScriptPath())) {
                throw new ServiceException("远程脚本路径不能为空");
            }
            return new ResolvedScript(mode, context.getScriptPath(), null, shell);
        }
        if (ScriptModeEnum.INLINE.getCode().equals(mode)) {
            if (StrUtil.isBlank(context.getScript())) {
                throw new ServiceException("手动脚本内容不能为空");
            }
            return new ResolvedScript(mode, null, context.getScript(), shell);
        }
        String script = firstNonBlank(str(context.getTaskParams().get("script")),
                str(context.getDeployParams().get("script")));
        if (StrUtil.isBlank(script)) {
            throw new ServiceException("SSH 部署缺少 script 参数");
        }
        return new ResolvedScript(ScriptModeEnum.TASK.getCode(), null, script, shell);
    }

    private static String firstNonBlank(String first, String second) {
        return StrUtil.isNotBlank(first) ? first : second;
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    /**
     * 解析结果
     *
     * @param mode   模式
     * @param path   远程路径
     * @param script 脚本文本
     * @param shell  解释器
     */
    public record ResolvedScript(int mode, String path, String script, String shell) {
    }
}
