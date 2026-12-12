package com.th.devops.biz.pipeline;

import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.CollUtil;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.dto.pipeline.PipelineDefinition;
import com.th.devops.api.dto.pipeline.StageDef;
import com.th.devops.api.dto.pipeline.TaskDef;
import com.th.devops.api.dto.pipeline.VariableDef;
import com.th.devops.api.entity.EnvVariable;
import com.th.devops.api.enums.FlagEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 变量解析：运行级 > 环境级 > 流水线级
 */
@Component
@RequiredArgsConstructor
public class VariableResolver {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([A-Za-z_][A-Za-z0-9_]*)}");
    private static final int MAX_DEPTH = 3;

    private final CipherTemplate cipherTemplate;

    /**
     * 合并三级变量，运行级覆盖环境级，环境级覆盖流水线级
     *
     * @param pipelineVariables 流水线变量
     * @param envVariables      环境变量
     * @param runVariables      运行级变量
     * @return 合并结果
     */
    public Map<String, String> merge(List<VariableDef> pipelineVariables, List<EnvVariable> envVariables,
                                     Map<String, String> runVariables) {
        Map<String, String> result = new HashMap<>();
        if (CollUtil.isNotEmpty(pipelineVariables)) {
            pipelineVariables.stream()
                    .filter(item -> item.getKey() != null)
                    .forEach(item -> result.put(item.getKey(), item.getValue()));
        }
        if (CollUtil.isNotEmpty(envVariables)) {
            for (EnvVariable variable : envVariables) {
                String value = FlagEnum.YES.getCode().equals(variable.getSecret())
                        ? cipherTemplate.decrypt(variable.getValueCipher()) : variable.getValueCipher();
                result.put(variable.getKey(), value);
            }
        }
        if (runVariables != null) {
            result.putAll(runVariables);
        }
        return result;
    }

    /**
     * 解析文本中的 ${VAR}，递归上限 3 层
     *
     * @param text 文本
     * @param vars 变量
     * @return 解析结果
     */
    public String resolveText(String text, Map<String, String> vars) {
        if (text == null || !text.contains("${")) {
            return text;
        }
        String value = text;
        for (int depth = 0; depth < MAX_DEPTH; depth++) {
            Matcher matcher = PLACEHOLDER.matcher(value);
            if (!matcher.find()) {
                return value;
            }
            StringBuffer buffer = new StringBuffer();
            do {
                String name = matcher.group(1);
                if (!vars.containsKey(name)) {
                    throw new ServiceException("变量[" + name + "]未定义");
                }
                matcher.appendReplacement(buffer, Matcher.quoteReplacement(vars.get(name)));
            } while (matcher.find());
            matcher.appendTail(buffer);
            value = buffer.toString();
        }
        if (PLACEHOLDER.matcher(value).find()) {
            throw new ServiceException("变量递归层级超过 " + MAX_DEPTH + " 层，请检查循环引用");
        }
        return value;
    }

    /**
     * 解析 DSL 中所有任务参数
     *
     * @param definition DSL
     * @param vars       变量
     */
    public void resolveDefinition(PipelineDefinition definition, Map<String, String> vars) {
        if (definition == null || definition.getStages() == null) {
            return;
        }
        for (StageDef stage : definition.getStages()) {
            stage.setWith(resolveMap(stage.getWith(), vars));
            if (stage.getTasks() == null) {
                continue;
            }
            for (TaskDef task : stage.getTasks()) {
                task.setWith(resolveMap(task.getWith(), vars));
            }
        }
    }

    /**
     * 收集敏感变量值，供日志脱敏
     *
     * @param pipelineVariables 流水线变量
     * @param envVariables      环境变量
     * @return 敏感值
     */
    public List<String> secretValues(List<VariableDef> pipelineVariables, List<EnvVariable> envVariables) {
        List<String> secrets = new ArrayList<>();
        if (CollUtil.isNotEmpty(pipelineVariables)) {
            pipelineVariables.stream()
                    .filter(item -> Boolean.TRUE.equals(item.getSecret()) && item.getValue() != null)
                    .forEach(item -> secrets.add(item.getValue()));
        }
        if (CollUtil.isNotEmpty(envVariables)) {
            for (EnvVariable variable : envVariables) {
                if (FlagEnum.YES.getCode().equals(variable.getSecret())) {
                    String value = cipherTemplate.decrypt(variable.getValueCipher());
                    if (value != null && !value.isEmpty()) {
                        secrets.add(value);
                    }
                }
            }
        }
        return secrets;
    }

    /**
     * 解析任意参数 Map
     *
     * @param params 参数
     * @param vars   变量
     * @return 解析后的参数
     */
    public Map<String, Object> resolveParams(Map<String, Object> params, Map<String, String> vars) {
        return resolveMap(params, vars);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> resolveMap(Map<String, Object> source, Map<String, String> vars) {
        if (source == null) {
            return null;
        }
        Map<String, Object> result = new HashMap<>();
        source.forEach((key, value) -> result.put(key, resolveObject(value, vars)));
        return result;
    }

    @SuppressWarnings("unchecked")
    private Object resolveObject(Object value, Map<String, String> vars) {
        if (value instanceof String text) {
            return resolveText(text, vars);
        }
        if (value instanceof Map<?, ?> map) {
            return resolveMap((Map<String, Object>) map, vars);
        }
        if (value instanceof List<?> list) {
            return list.stream().map(item -> resolveObject(item, vars)).toList();
        }
        return value;
    }
}
