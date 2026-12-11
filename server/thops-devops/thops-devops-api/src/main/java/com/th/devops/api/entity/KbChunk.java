package com.th.devops.api.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 知识库切块
 */
@Data
@TableName("dev_kb_chunk")
public class KbChunk {

    @TableId
    private Long id;

    private Long documentId;

    private Integer chunkIndex;

    private String content;

    /**
     * 全文检索向量，由数据库生成列自动维护
     */
    @TableField(select = false, exist = false)
    private String contentTsv;

    private Date createTime;

    private Integer isDeleted;
}
