package com.th.devops.biz.util;

import com.th.common.core.utils.StrUtil;

/**
 * 制品 tag 生成
 */
public final class TagGenerator {

    private TagGenerator() {
    }

    /**
     * 生成 tag：{分支/环境标识}-{短SHA}-{构建号}
     *
     * @param branch  分支名
     * @param sha     commit
     * @param buildNo 构建号
     * @return tag
     */
    public static String generate(String branch, String sha, Integer buildNo) {
        String branchSlug = StrUtil.isBlank(branch) ? "main" : branch.trim();
        branchSlug = branchSlug.replace('/', '-').replace('\\', '-').replace('_', '-');
        if (branchSlug.length() > 40) {
            branchSlug = branchSlug.substring(0, 40);
        }
        String shortSha = StrUtil.isBlank(sha) ? "0000000" : sha.trim();
        if (shortSha.length() > 7) {
            shortSha = shortSha.substring(0, 7);
        }
        return branchSlug + "-" + shortSha + "-" + (buildNo == null ? 0 : buildNo);
    }
}
