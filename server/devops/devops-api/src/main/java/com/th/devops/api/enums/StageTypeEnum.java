package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 阶段类型
 */
@Getter
@AllArgsConstructor
public enum StageTypeEnum implements CodeDesc {
    CHECKOUT(1, "拉代码", ExecutorTypeEnum.JENKINS),
    BUILD(2, "构建", ExecutorTypeEnum.JENKINS),
    TEST(3, "单测", ExecutorTypeEnum.JENKINS),
    QUALITY(4, "质量扫描", ExecutorTypeEnum.JENKINS),
    ARTIFACT(5, "制品", ExecutorTypeEnum.JENKINS),
    DEPLOY(6, "部署", ExecutorTypeEnum.PLATFORM),
    SMOKE(7, "冒烟", ExecutorTypeEnum.PLATFORM),
    APPROVAL(8, "审批", ExecutorTypeEnum.PLATFORM),
    CUSTOM(9, "自定义", null);

    private final Integer code;
    private final String desc;

    /**
     * 固定执行体：非空时不允许改
     */
    private final ExecutorTypeEnum fixedExecutor;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static StageTypeEnum of(Integer code) {
        for (StageTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 按编码取枚举
     *
     * @param code 编码字符串
     * @return 枚举，未命中返回 null
     */
    public static StageTypeEnum of(String code) {
        try {
            return of(Integer.valueOf(code));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
