package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.devops.api.dto.query.NotifyQuery;
import com.th.devops.api.entity.Approval;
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
     * 投递审批待处理卡片，走 outbox 以获得重试与通知记录
     *
     * @param approval        审批单
     * @param envType         环境类型
     * @param wecomContent    企微 markdown
     * @param dingText        钉钉卡片正文
     * @param wecomApproveUrl 企微同意链接
     * @param wecomRejectUrl  企微拒绝链接
     * @param dingApproveUrl  钉钉同意链接
     * @param dingRejectUrl   钉钉拒绝链接
     */
    void dispatchApproval(Approval approval, Integer envType, String wecomContent, String dingText,
                          String wecomApproveUrl, String wecomRejectUrl,
                          String dingApproveUrl, String dingRejectUrl);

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
