package com.th.devops.biz.git;

import java.util.List;

/**
 * 代码 diff
 */
public record CodeDiff(String baseSha, String headSha, List<FileDiff> files) {

    /**
     * 单文件 diff
     */
    public record FileDiff(String path, String patch) {
    }
}
