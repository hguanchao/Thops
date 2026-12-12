package com.th.devops.biz.insight;

import lombok.Data;

/**
 * 知识库检索结果行
 */
@Data
public class KbSearchRow {

    /** 切块id，混合检索时用于两路结果合并去重 */
    private Long chunkId;

    private Long documentId;

    private String title;

    private Integer chunkIndex;

    private String content;

    private Double rank;
}
