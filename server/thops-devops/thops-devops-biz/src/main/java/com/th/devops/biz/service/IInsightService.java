package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.devops.api.dto.query.AuditQuery;
import com.th.devops.api.dto.query.StatQuery;
import com.th.devops.api.vo.AuditVO;
import com.th.devops.api.vo.DoraVO;
import com.th.devops.api.vo.AiStatVO;
import com.th.devops.api.vo.StatVO;
import com.th.devops.api.vo.TraceVO;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

/**
 * 审计与统计服务
 */
public interface IInsightService {

    /**
     * 审计分页
     *
     * @param body 查询
     * @return 分页
     */
    IPage<AuditVO> auditPage(AuditQuery body);

    /**
     * 统计列表
     *
     * @param body 查询
     * @return 统计
     */
    List<StatVO> stat(StatQuery body);

    /**
     * DORA 指标
     *
     * @param body 查询
     * @return 指标
     */
    DoraVO dora(StatQuery body);

    /**
     * AI 归因统计
     *
     * @return 统计
     */
    AiStatVO aiStat();

    /**
     * 发布追溯链
     *
     * @param releaseId 发布id
     * @return 链路
     */
    TraceVO trace(Long releaseId);

    /**
     * 导出审计
     *
     * @param body     查询
     * @param response 响应
     */
    void exportAudit(AuditQuery body, HttpServletResponse response);

    /**
     * 导出统计
     *
     * @param body     查询
     * @param response 响应
     */
    void exportStat(StatQuery body, HttpServletResponse response);

    /**
     * 聚合某日统计
     *
     * @param date 日期 yyyy-MM-dd
     */
    void aggregate(String date);
}
