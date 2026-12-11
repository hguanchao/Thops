package com.th.devops.biz.precheck;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 预检审查结果
 */
@Data
public class PrecheckResult {

    private boolean passed;

    private String severity = "LOW";

    private String summary;

    private List<Finding> findings = new ArrayList<>();

    /**
     * 单条发现
     */
    @Data
    public static class Finding {
        private String file;
        private String issue;
        private String suggestion;
    }
}
