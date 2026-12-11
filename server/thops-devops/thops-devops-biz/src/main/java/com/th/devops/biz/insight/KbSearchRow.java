package com.th.devops.biz.insight;

import lombok.Data;

/**
 * 知识库检索结果行
 */
@Data
public class KbSearchRow {

    private Long documentId;

    private String title;

    private Integer chunkIndex;

    private String content;

    private Double rank;
}
