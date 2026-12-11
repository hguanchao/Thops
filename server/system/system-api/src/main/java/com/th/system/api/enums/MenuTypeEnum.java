package com.th.system.api.enums;

import com.th.common.core.constant.IntConst;
import com.th.common.core.utils.ObjUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 菜单类型
 */
@Getter
@AllArgsConstructor
public enum MenuTypeEnum {
    DIR(IntConst.ZERO, "目录"),
    MENU(IntConst.ONE, "菜单"),
    BUTTON(IntConst.TWO, "按钮");

    private final Integer code;

    private final String desc;

    /**
     * 判断类型是否属于已定义取值
     *
     * @param code 类型
     * @return 是否已定义
     */
    public static boolean contains(Integer code) {
        return Arrays.stream(values()).anyMatch(item -> ObjUtil.equals(item.getCode(), code));
    }

    /**
     * 按取值查找枚举
     *
     * @param code 类型
     * @return 对应枚举，未定义时返回 null
     */
    public static MenuTypeEnum of(Integer code) {
        return Arrays.stream(values())
                .filter(item -> ObjUtil.equals(item.getCode(), code))
                .findFirst()
                .orElse(null);
    }
}
