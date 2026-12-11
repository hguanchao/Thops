package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 阶段类型
 *
 * <p>固定 10 类：1–6 为 CI 段（Jenkins 执行），7–10 为 CD 段（平台执行）。
 * 拉代码不再作为独立阶段，由「预检」阶段内的 git-checkout 任务完成。
 */
@Getter
@AllArgsConstructor
public enum StageTypeEnum implements CodeDesc {
    PRECHECK(1, "预检", ExecutorTypeEnum.JENKINS),
    BUILD(2, "构建", ExecutorTypeEnum.JENKINS),
    UNIT_TEST(3, "单元测试", ExecutorTypeEnum.JENKINS),
    STATIC_SCAN(4, "静态扫描", ExecutorTypeEnum.JENKINS),
    QUALITY_GATE(5, "质量门禁", ExecutorTypeEnum.JENKINS),
    ARTIFACT(6, "制品入库", ExecutorTypeEnum.JENKINS),
    DEPLOY_NON_PROD(7, "部署非生产", ExecutorTypeEnum.PLATFORM),
    INTEGRATION_TEST(8, "集成测试", ExecutorTypeEnum.PLATFORM),
    ADMISSION(9, "准入", ExecutorTypeEnum.PLATFORM),
    PRODUCTION_RELEASE(10, "生产发布", ExecutorTypeEnum.PLATFORM);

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
