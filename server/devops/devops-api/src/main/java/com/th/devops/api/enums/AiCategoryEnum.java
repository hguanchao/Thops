package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * AI 根因分类（9 类）
 */
@Getter
@AllArgsConstructor
public enum AiCategoryEnum implements CodeDesc {
    COMPILE(1, "代码编译错误"),
    DEPENDENCY(2, "依赖缺失"),
    TEST(3, "单元测试失败"),
    QUALITY_GATE(4, "质量门禁未通过"),
    IMAGE(5, "镜像构建或推送失败"),
    DEPLOY(6, "部署失败"),
    ENV_CONFIG(7, "环境或配置问题"),
    RESOURCE(8, "资源不足"),
    OTHER(9, "其他");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 OTHER
     */
    public static AiCategoryEnum of(Integer code) {
        for (AiCategoryEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return OTHER;
    }

    /**
     * 按名称取枚举，模型输出非法名称时兜底 OTHER
     *
     * @param name 名称
     * @return 枚举
     */
    public static AiCategoryEnum ofName(String name) {
        if (name == null) {
            return OTHER;
        }
        for (AiCategoryEnum item : values()) {
            if (item.name().equalsIgnoreCase(name)) {
                return item;
            }
        }
        return OTHER;
    }
}
