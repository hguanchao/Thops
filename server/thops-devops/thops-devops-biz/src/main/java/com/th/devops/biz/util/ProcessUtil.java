package com.th.devops.biz.util;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 本地子进程执行，捕获合并输出与退出码
 */
public final class ProcessUtil {

    private ProcessUtil() {
    }

    /**
     * 执行命令
     *
     * @param command 命令
     * @param env     环境变量
     * @param timeout 超时秒数
     * @return 结果
     * @throws Exception 中断或 IO 异常
     */
    public static Result run(List<String> command, Map<String, String> env, int timeout) throws Exception {
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.redirectErrorStream(true);
        if (env != null) {
            builder.environment().putAll(env);
        }
        Process process = builder.start();
        List<String> lines = new ArrayList<>();
        StringBuilder output = new StringBuilder();
        // 输出必须在独立线程读取，避免管道写满后进程阻塞、waitFor 永远等不到退出
        Thread readerThread = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    lines.add(line);
                    output.append(line).append('\n');
                }
            } catch (Exception ignored) {
                // 进程被强制结束时流关闭，忽略读取异常
            }
        }, "thops-process-reader");
        readerThread.setDaemon(true);
        readerThread.start();
        boolean finished = process.waitFor(timeout, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            readerThread.join(2000);
            return new Result(-1, output + "\n[命令执行超时]", lines);
        }
        readerThread.join(2000);
        return new Result(process.exitValue(), output.toString(), lines);
    }

    /**
     * 执行结果
     *
     * @param exitCode 退出码
     * @param output   合并输出
     * @param lines    行
     */
    public record Result(int exitCode, String output, List<String> lines) {
        /**
         * 是否成功
         *
         * @return 退出码为 0
         */
        public boolean success() {
            return exitCode == 0;
        }
    }
}
