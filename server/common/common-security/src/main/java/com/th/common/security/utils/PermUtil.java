package com.th.common.security.utils;

import com.th.common.core.constant.StrConst;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.security.model.AuthPerm;

import java.util.List;

/**
 * 权限标识匹配
 *
 * <p>标识格式为「模块:资源:动作」，按段比对，段数必须一致；任一侧的某一段为 {@code *} 时该段视为通过。
 * 两侧都允许通配，是为了让菜单上配置的模块级标识与接口注解上声明的动作级标识互相匹配；
 * 段数不做前缀放宽，否则少写一段的标识会意外扩大授权范围。
 *
 * <p>切面与业务层的「是否平台管理员」判断共用本类，避免两处规则漂移。
 */
public final class PermUtil {

    private PermUtil() {
    }

    /**
     * 判断持有的权限中是否存在满足所需标识的一项
     *
     * @param permissions 用户持有的权限
     * @param required    所需的权限标识，命中任意一个即通过
     * @return 是否满足
     */
    public static boolean matches(List<AuthPerm> permissions, String... required) {
        if (CollUtil.isEmpty(permissions) || required == null || required.length == 0) {
            return false;
        }
        for (AuthPerm perm : permissions) {
            if (matchesNode(perm, required)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 递归匹配菜单树：登录返回的权限是树结构，按钮权限在子节点上
     *
     * @param perm     当前节点
     * @param required 所需权限
     * @return 是否满足
     */
    private static boolean matchesNode(AuthPerm perm, String... required) {
        if (perm == null) {
            return false;
        }
        for (String item : required) {
            if (matches(perm.getPerms(), item)) {
                return true;
            }
        }
        if (CollUtil.isNotEmpty(perm.getChildren())) {
            for (AuthPerm child : perm.getChildren()) {
                if (matchesNode(child, required)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 判断单个持有的标识是否满足所需标识
     *
     * @param held     持有的权限标识
     * @param required 所需的权限标识
     * @return 是否满足
     */
    public static boolean matches(String held, String required) {
        // 菜单表的权限标识可为空，先挡掉空值；空标识也必然匹配不上
        if (StrUtil.isBlank(held) || StrUtil.isBlank(required)) {
            return false;
        }
        // 末尾空段必须保留，否则 a:b: 会被截成两段，与 a:b 混为一谈
        String[] left = held.split(StrConst.COLON, -1);
        String[] right = required.split(StrConst.COLON, -1);
        if (left.length != right.length) {
            return false;
        }
        for (int i = 0; i < left.length; i++) {
            boolean hit = StrConst.ASTERISK.equals(left[i])
                    || StrConst.ASTERISK.equals(right[i])
                    || left[i].equals(right[i]);
            if (!hit) {
                return false;
            }
        }
        return true;
    }
}
