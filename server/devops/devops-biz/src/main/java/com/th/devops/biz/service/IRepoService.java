package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.common.jdbc.base.IService;
import com.th.devops.api.dto.RepoDTO;
import com.th.devops.api.dto.query.RepoQuery;
import com.th.devops.api.entity.Repo;
import com.th.devops.api.vo.RepoTestVO;
import com.th.devops.api.vo.RepoVO;

import java.util.List;

/**
 * 代码源服务
 */
public interface IRepoService extends IService<Repo> {

    /**
     * 分页列表
     *
     * @param body 查询条件
     * @return 分页
     */
    IPage<RepoVO> pageList(RepoQuery body);

    /**
     * 保存
     *
     * @param body 表单
     * @return 是否成功
     */
    boolean save(RepoDTO body);

    /**
     * 详情
     *
     * @param id 主键
     * @return 详情
     */
    RepoVO detail(Long id);

    /**
     * 删除
     *
     * @param ids 主键
     * @return 是否成功
     */
    boolean deleted(List<Long> ids);

    /**
     * 连通性测试
     *
     * @param body 表单
     * @return 结果
     */
    RepoTestVO test(RepoDTO body);

    /**
     * 取明文 Token，仅供服务内部调用
     *
     * @param repo 代码源
     * @return Token
     */
    String decryptToken(Repo repo);
}
