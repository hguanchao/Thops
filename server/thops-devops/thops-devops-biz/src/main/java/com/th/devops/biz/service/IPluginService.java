package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.devops.api.dto.PluginDTO;
import com.th.devops.api.dto.PluginGrantDTO;
import com.th.devops.api.dto.PluginPublishDTO;
import com.th.devops.api.dto.PluginVersionDTO;
import com.th.devops.api.dto.query.PluginQuery;
import com.th.devops.api.vo.PluginDetailVO;
import com.th.devops.api.vo.PluginGrantVO;
import com.th.devops.api.vo.PluginMarketVO;

import java.math.BigDecimal;
import java.util.List;

/**
 * 任务市场服务
 */
public interface IPluginService {

    IPage<PluginMarketVO> pageList(PluginQuery query);

    PluginDetailVO detail(Long id);

    List<PluginGrantVO> grants(Long pluginId);

    boolean save(PluginDTO body);

    boolean offline(Long id);

    boolean rate(Long id, BigDecimal rating);

    Long addVersion(PluginVersionDTO body);

    boolean grant(PluginGrantDTO body);

    boolean revoke(Long id);

    Long publish(PluginPublishDTO body);

    void recordUsage(String code, Long projectId);
}
