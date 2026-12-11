package com.th.devops.biz.util;

import com.th.common.core.utils.JsonUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * JSON Schema 轻量校验
 *
 * <p>只覆盖插件参数用到的子集：type、required、properties、enum、minimum、maximum。
 * 不引入完整 JSON Schema 解析器，规则足够表达内置插件参数。
 */
public final class JsonSchemaValidator {

    private JsonSchemaValidator() {
    }

    /**
     * 校验参数
     *
     * @param params 参数
     * @param schema schema JSON
     * @return 错误信息，通过时返回 null
     */
    @SuppressWarnings("unchecked")
    public static String validate(Map<String, Object> params, String schema) {
        if (StrUtil.isBlank(schema)) {
            return null;
        }
        Map<String, Object> schemaMap = JsonUtil.toBean(schema, Map.class);
        if (schemaMap == null) {
            return null;
        }
        return validateObject(params == null ? Map.of() : params, schemaMap, "");
    }

    @SuppressWarnings("unchecked")
    private static String validateObject(Map<String, Object> params, Map<String, Object> schema, String path) {
        Object required = schema.get("required");
        if (required instanceof Collection<?> requiredFields) {
            for (Object field : requiredFields) {
                String name = String.valueOf(field);
                Object value = params.get(name);
                if (ObjUtil.isEmpty(value) && !params.containsKey(name)) {
                    return path + name + " 不能为空";
                }
                if (value instanceof String text && StrUtil.isBlank(text)) {
                    return path + name + " 不能为空";
                }
            }
        }
        Object properties = schema.get("properties");
        if (properties instanceof Map<?, ?> propertyMap) {
            for (Map.Entry<?, ?> entry : propertyMap.entrySet()) {
                String name = String.valueOf(entry.getKey());
                if (!(entry.getValue() instanceof Map<?, ?> rawSchema)) {
                    continue;
                }
                Map<String, Object> propertySchema = (Map<String, Object>) rawSchema;
                Object value = params.get(name);
                if (value == null) {
                    continue;
                }
                String error = validateValue(value, propertySchema, path + name + " ");
                if (error != null) {
                    return error;
                }
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static String validateValue(Object value, Map<String, Object> schema, String path) {
        Object type = schema.get("type");
        if (type instanceof String typeName) {
            boolean matched = switch (typeName) {
                case "string" -> value instanceof String;
                case "integer" -> value instanceof Integer || value instanceof Long;
                case "number" -> value instanceof Number;
                case "boolean" -> value instanceof Boolean;
                case "array" -> value instanceof List<?>;
                case "object" -> value instanceof Map<?, ?>;
                default -> true;
            };
            if (!matched) {
                return path + "类型应为 " + typeName;
            }
        }
        Object enumValues = schema.get("enum");
        if (enumValues instanceof Collection<?> values
                && values.stream().noneMatch(item -> String.valueOf(item).equals(String.valueOf(value)))) {
            return path + "取值不在允许范围";
        }
        if (value instanceof Number number) {
            BigDecimal decimal = new BigDecimal(number.toString());
            Object minimum = schema.get("minimum");
            if (minimum instanceof Number min && decimal.compareTo(new BigDecimal(min.toString())) < 0) {
                return path + "不能小于 " + min;
            }
            Object maximum = schema.get("maximum");
            if (maximum instanceof Number max && decimal.compareTo(new BigDecimal(max.toString())) > 0) {
                return path + "不能大于 " + max;
            }
        }
        if (value instanceof Map<?, ?> nested && schema.get("properties") instanceof Map<?, ?>) {
            return validateObject((Map<String, Object>) nested, schema, path + ".");
        }
        return null;
    }
}
