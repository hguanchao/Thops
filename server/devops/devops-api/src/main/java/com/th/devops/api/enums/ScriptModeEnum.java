package com.th.devops.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 部署脚本来源
 */
@Getter
@AllArgsConstructor
public enum ScriptModeEnum implements CodeDesc {
    REMOTE_PATH(1, "远程脚本路径"),
    INLINE(2, "手动脚本"),
    TASK(3, "流水线任务脚本");

    private final Integer code;
    private final String desc;

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举，未命中返回 null
     */
    public static ScriptModeEnum of(Integer code) {
        for (ScriptModeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
