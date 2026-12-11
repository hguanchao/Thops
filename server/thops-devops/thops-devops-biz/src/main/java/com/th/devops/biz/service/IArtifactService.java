package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.devops.api.dto.ArtifactCallbackDTO;
import com.th.devops.api.dto.query.ArtifactQuery;
import com.th.devops.api.vo.ArtifactDetailVO;
import com.th.devops.api.vo.ArtifactVO;

import java.util.List;

/**
 * 制品服务
 */
public interface IArtifactService {

    /**
     * 分页
     *
     * @param body 查询
     * @return 分页
     */
    IPage<ArtifactVO> pageList(ArtifactQuery body);

    /**
     * 详情
     *
     * @param id 制品id
     * @return 详情
     */
    ArtifactDetailVO detail(Long id);

    /**
     * 登记制品
     *
     * @param body 回调
     * @return 制品id
     */
    Long register(ArtifactCallbackDTO body);

    /**
     * 晋级
     *
     * @param id 制品id
     * @return 是否成功
     */
    boolean promote(Long id);

    /**
     * 删除
     *
     * @param ids 制品id
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);

    /**
     * 保留策略清理
     */
    void clean();
}
