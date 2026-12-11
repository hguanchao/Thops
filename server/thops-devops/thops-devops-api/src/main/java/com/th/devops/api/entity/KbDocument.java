package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.th.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 知识库文档
 */
@Data
@TableName("dev_kb_document")
@EqualsAndHashCode(callSuper = true)
public class KbDocument extends BaseEntity {

    @TableId
    private Long id;

    private String title;

    private String category;

    private String content;

    private String source;

    private Integer enabled;
}
