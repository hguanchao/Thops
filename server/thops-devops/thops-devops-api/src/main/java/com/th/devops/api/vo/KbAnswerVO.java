package com.th.devops.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 知识问答结果
 */
@Data
@Schema(description = "知识问答结果")
public class KbAnswerVO {

    @Schema(description = "回答（AI 生成或检索片段拼接）")
    private String answer;

    @Schema(description = "来源 1=AI生成 2=检索兜底")
    private Integer source;

    @Schema(description = "引用片段")
    private List<KbHitVO> hits;

    @Schema(description = "文档id列表")
    private List<Long> documentIds;
}
