package com.th.common.core.enums;

import com.th.common.core.constant.IntConst;
import com.th.common.core.utils.ObjUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 性别字典，附带默认头像
 */
@Getter
@AllArgsConstructor
public enum GenderEnum {
    MAN(IntConst.ONE, "男", "https://cdn4.iconfinder.com/data/icons/avatars-xmas-giveaway/128/man_male_avatar_portrait-128.png"),
    GIRL(IntConst.TWO, "女", "https://cdn4.iconfinder.com/data/icons/avatars-xmas-giveaway/128/girl_avatar_child_kid-128.png"),
    ;

    private final Integer code;
    private final String desc;
    private final String avatar;

    /**
     * 按取值查找枚举
     *
     * @param code 性别
     * @return 对应枚举，未定义时返回 null
     */
    public static GenderEnum of(Integer code) {
        return Arrays.stream(values())
                .filter(item -> ObjUtil.equals(item.code, code))
                .findFirst()
                .orElse(null);
    }

    /**
     * 判断取值是否已定义
     *
     * @param code 性别
     * @return 是否已定义
     */
    public static boolean contains(Integer code) {
        return of(code) != null;
    }

    /**
     * 按取值比较
     *
     * @param code 性别
     * @return 是否相等
     */
    public boolean is(Integer code) {
        return ObjUtil.equals(this.code, code);
    }

    /**
     * 根据性别获取默认头像
     *
     * @param gender 性别
     * @return 头像路径，未定义时返回 null
     */
    public static String getAvatar(Integer gender) {
        GenderEnum item = of(gender);
        return item == null ? null : item.avatar;
    }
}
