package com.th.devops.biz.service;

import com.th.devops.api.dto.RunStartDTO;
import com.th.devops.biz.git.WebhookEvent;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.Pipeline;
import com.th.devops.api.dto.StageCallbackDTO;
import com.th.devops.api.dto.query.RunQuery;
import com.th.devops.api.vo.RunDetailVO;
import com.th.devops.api.vo.RunTaskLogVO;
import com.th.devops.api.vo.RunVO;
import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.List;

/**
 * 运行服务
 */
public interface IRunService {

    /**
     * 手动触发
     *
     * @param body 触发参数
     * @return 运行id
     */
    Long start(RunStartDTO body);

    /**
     * Webhook 触发
     *
     * @param app      应用
     * @param pipeline 流水线
     * @param event    事件
     * @return 运行id
     */
    Long startByWebhook(App app, Pipeline pipeline, WebhookEvent event);

    /**
     * 分页列表
     *
     * @param body 查询
     * @return 分页
     */
    IPage<RunVO> pageList(RunQuery body);

    /**
     * 详情
     *
     * @param id 运行id
     * @return 详情
     */
    RunDetailVO detail(Long id);

    /**
     * 日志
     *
     * @param runId    运行id
     * @param stageKey 阶段标识，可空
     * @param taskKey  任务标识，可空
     * @return 日志
     */
    List<RunTaskLogVO> logs(Long runId, String stageKey, String taskKey);

    /**
     * 取消运行
     *
     * @param id 运行id
     * @return 是否成功
     */
    boolean cancel(Long id);

    /**
     * 阶段回调
     *
     * @param body 回调
     */
    void stageCallback(StageCallbackDTO body);

    /**
     * 构建期门禁失败
     *
     * @param runId    运行id
     * @param stageKey 阶段标识
     * @param taskKey  任务标识，可空
     * @param message  失败原因
     */
    void gateFailed(Long runId, String stageKey, String taskKey, String message);

    /**
     * 取消运行（内部使用）
     *
     * @param runId  运行id
     * @param reason 原因
     */
    void cancelInternal(Long runId, String reason);
}
