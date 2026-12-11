package com.th.devops.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.jdbc.provider.Page;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.dto.RepoDTO;
import com.th.devops.api.dto.query.RepoQuery;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.Repo;
import com.th.devops.api.enums.RepoTypeEnum;
import com.th.devops.api.vo.RepoTestVO;
import com.th.devops.api.vo.RepoVO;
import com.th.devops.biz.constant.DevopsError;
import com.th.devops.biz.git.GitProviderFactory;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.RepoMapper;
import com.th.devops.biz.service.IRepoService;
import com.th.devops.biz.util.MaskUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 代码源服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RepoServiceImpl extends ServiceImpl<RepoMapper, Repo> implements IRepoService {

    private final CipherTemplate cipherTemplate;
    private final GitProviderFactory gitProviderFactory;
    private final AppMapper appMapper;

    @Override
    public IPage<RepoVO> pageList(RepoQuery body) {
        LambdaQueryWrapper<Repo> wrapper = Wrappers.<Repo>lambdaQuery()
                .like(StrUtil.isNotBlank(body.getName()), Repo::getName, body.getName())
                .eq(ObjUtil.isNotEmpty(body.getType()), Repo::getType, body.getType())
                .orderByDesc(Repo::getCreateTime);
        IPage<Repo> page = page(Page.create(body), wrapper);
        IPage<RepoVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toVO).toList());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(RepoDTO body) {
        if (RepoTypeEnum.of(body.getType()) == null) {
            throw new ServiceException("不支持的代码源类型");
        }
        Repo repo = BeanUtil.copy(body, Repo.class);
        Repo existing = ObjUtil.isEmpty(body.getId()) ? null : getById(body.getId());
        if (ObjUtil.isNotEmpty(body.getId()) && existing == null) {
            throw new ServiceException("代码源不存在");
        }
        if (StrUtil.isNotBlank(body.getToken())) {
            repo.setTokenCipher(cipherTemplate.encrypt(body.getToken().trim()));
        } else if (existing != null) {
            repo.setTokenCipher(existing.getTokenCipher());
        } else {
            throw new ServiceException("AccessToken 不能为空");
        }
        if (StrUtil.isBlank(repo.getDefaultBranch())) {
            repo.setDefaultBranch("main");
        }
        return saveOrUpdate(repo);
    }

    @Override
    public RepoVO detail(Long id) {
        Repo repo = getById(id);
        if (repo == null) {
            throw new ServiceException("代码源不存在");
        }
        return toVO(repo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的代码源");
        }
        long count = appMapper.selectCount(Wrappers.<App>lambdaQuery().in(App::getRepoId, ids));
        if (count > 0) {
            throw new ServiceException("代码源已被应用绑定，请先解绑");
        }
        return removeByIds(ids);
    }

    @Override
    public RepoTestVO test(RepoDTO body) {
        String token = body.getToken();
        if (StrUtil.isBlank(token) && ObjUtil.isNotEmpty(body.getId())) {
            Repo repo = getById(body.getId());
            if (repo == null) {
                throw new ServiceException("代码源不存在");
            }
            token = decryptToken(repo);
        }
        if (StrUtil.isBlank(token)) {
            throw new ServiceException(DevopsError.REPO_CONNECT, "AccessToken 不能为空");
        }
        long start = System.currentTimeMillis();
        String defaultBranch = gitProviderFactory.get(body.getType()).testConnection(body.getUrl(), token.trim());
        if (StrUtil.isBlank(defaultBranch)) {
            throw new ServiceException(DevopsError.REPO_CONNECT, "未能读取仓库默认分支");
        }
        RepoTestVO vo = new RepoTestVO();
        vo.setPassed(true);
        vo.setDefaultBranch(defaultBranch);
        vo.setLatencyMs(System.currentTimeMillis() - start);
        return vo;
    }

    @Override
    public String decryptToken(Repo repo) {
        if (repo == null || StrUtil.isBlank(repo.getTokenCipher())) {
            return null;
        }
        return cipherTemplate.decrypt(repo.getTokenCipher());
    }

    private RepoVO toVO(Repo repo) {
        RepoVO vo = BeanUtil.copy(repo, RepoVO.class);
        try {
            vo.setTokenMask(MaskUtil.maskToken(cipherTemplate.decrypt(repo.getTokenCipher())));
        } catch (Exception e) {
            vo.setTokenMask("****");
        }
        return vo;
    }
}
