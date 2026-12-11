package com.th.devops.biz.executor;

import lombok.Data;

/**
 * 执行结果
 */
@Data
public class StepResult {

    private boolean success;

    private Integer exitCode;

    private String message;

    private String log;

    /**
     * 成功结果
     *
     * @param log 日志
     * @return 结果
     */
    public static StepResult success(String log) {
        StepResult result = new StepResult();
        result.setSuccess(true);
        result.setExitCode(0);
        result.setLog(log);
        return result;
    }

    /**
     * 失败结果
     *
     * @param exitCode 退出码
     * @param message  失败原因
     * @param log      日志
     * @return 结果
     */
    public static StepResult fail(Integer exitCode, String message, String log) {
        StepResult result = new StepResult();
        result.setSuccess(false);
        result.setExitCode(exitCode);
        result.setMessage(message);
        result.setLog(log);
        return result;
    }
}
