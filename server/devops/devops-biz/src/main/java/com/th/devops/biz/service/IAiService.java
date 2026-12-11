package com.th.devops.biz.service;

import com.th.devops.api.dto.AiFeedbackDTO;
import com.th.devops.api.vo.AiAnalysisVO;
import com.th.devops.biz.pipeline.RunFinishedEvent;

/**
 * AI 失败归因服务
 */
public interface IAiService {

    /**
     * 归因
     *
     * @param runId  运行id
     * @param manual 是否手动触发
     * @return 归因结果
     */
    AiAnalysisVO analyze(Long runId, boolean manual);

    /**
     * 反馈
     *
     * @param body 反馈
     * @return 是否成功
     */
    boolean feedback(AiFeedbackDTO body);

    /**
     * 运行结束监听
     *
     * @param event 事件
     */
    void onRunFinished(RunFinishedEvent event);
}
