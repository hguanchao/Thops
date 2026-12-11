package com.th.devops.biz.util;

import java.util.ArrayList;
import java.util.List;

/**
 * 文本行差异，用于版本对比
 */
public final class TextDiffUtil {

    private TextDiffUtil() {
    }

    /**
     * 计算行级差异
     *
     * @param left  左侧文本
     * @param right 右侧文本
     * @return 差异行，前缀 - 删除、+ 新增
     */
    public static List<String> diff(String left, String right) {
        String[] a = left == null ? new String[0] : left.split("\n", -1);
        String[] b = right == null ? new String[0] : right.split("\n", -1);
        int[][] dp = new int[a.length + 1][b.length + 1];
        for (int i = a.length - 1; i >= 0; i--) {
            for (int j = b.length - 1; j >= 0; j--) {
                dp[i][j] = a[i].equals(b[j]) ? dp[i + 1][j + 1] + 1
                        : Math.max(dp[i + 1][j], dp[i][j + 1]);
            }
        }
        List<String> lines = new ArrayList<>();
        int i = 0;
        int j = 0;
        while (i < a.length && j < b.length) {
            if (a[i].equals(b[j])) {
                lines.add("  " + a[i]);
                i++;
                j++;
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                lines.add("- " + a[i]);
                i++;
            } else {
                lines.add("+ " + b[j]);
                j++;
            }
        }
        while (i < a.length) {
            lines.add("- " + a[i++]);
        }
        while (j < b.length) {
            lines.add("+ " + b[j++]);
        }
        return lines;
    }
}
