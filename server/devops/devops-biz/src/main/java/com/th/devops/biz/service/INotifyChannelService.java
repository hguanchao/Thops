package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.jdbc.base.IService;
import com.th.devops.api.dto.NotifyChannelDTO;
import com.th.devops.api.entity.NotifyChannel;
import com.th.devops.api.vo.NotifyChannelVO;

import java.util.List;

/**
 * 通知渠道服务
 */
public interface INotifyChannelService extends IService<NotifyChannel> {

    /**
     * 渠道列表
     *
     * @return 渠道
     */
    List<NotifyChannelVO> pageList();

    /**
     * 保存
     *
     * @param body 表单
     * @return 是否成功
     */
    boolean save(NotifyChannelDTO body);

    /**
     * 删除
     *
     * @param ids 渠道id
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);

    /**
     * 启用的渠道
     *
     * @return 渠道
     */
    List<NotifyChannel> listEnabled();
}
