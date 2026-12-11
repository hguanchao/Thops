package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.devops.api.dto.query.NotifyQuery;
import com.th.devops.api.enums.NotifyEventEnum;
import com.th.devops.api.vo.NotifyRecordVO;

import java.util.Map;

/**
 * 通知服务
 */
public interface INotifyService {

    /**
     * 投递通知事件（写 outbox）
     *
     * @param event   事件
     * @param context 上下文
     */
    void dispatch(NotifyEventEnum event, Map<String, Object> context);

    /**
     * 通知记录分页
     *
     * @param body 查询
     * @return 分页
     */
    IPage<NotifyRecordVO> pageList(NotifyQuery body);

    /**
     * 手动重发
     *
     * @param id 记录id
     * @return 是否成功
     */
    boolean resend(Long id);
}
