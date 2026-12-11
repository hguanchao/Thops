package com.th.devops.biz.service.impl;

import com.th.common.cache.utils.RedisUtil;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.http.HttpStatus;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.security.utils.CipherTemplate;
import com.th.devops.api.dto.AppRepoBindDTO;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.Repo;
import com.th.devops.api.enums.RepoTypeEnum;
import com.th.devops.api.vo.CommitVO;
import com.th.devops.api.vo.WebhookVO;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.constant.DevopsConst;
import com.th.devops.biz.constant.DevopsError;
import com.th.devops.biz.git.GitProvider;
import com.th.devops.biz.git.GitProviderFactory;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.RepoMapper;
import com.th.devops.biz.service.IAppRepoService;
import com.th.devops.biz.service.IRepoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 应用代码源服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppRepoServiceImpl implements IAppRepoService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppMapper appMapper;
    private final RepoMapper repoMapper;
    private final IRepoService repoService;
    private final GitProviderFactory gitProviderFactory;
    private final CipherTemplate cipherTemplate;
    private final DevopsProperties properties;

    @Override
    @SuppressWarnings("unchecked")
    public List<String> branches(Long appId) {
        Repo repo = requireRepo(appId);
        String cacheKey = DevopsConst.REPO_CACHE_PREFIX + repo.getId() + ":branches";
        Object cached = RedisUtil.get(cacheKey);
        if (cached instanceof List<?> list) {
            return (List<String>) list;
        }
        GitProvider provider = gitProviderFactory.get(repo.getType());
        List<String> branches = provider.listBranches(repo.getUrl(), repoService.decryptToken(repo));
        RedisUtil.set(cacheKey, branches, 60);
        return branches;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<CommitVO> commits(Long appId, String branch) {
        Repo repo = requireRepo(appId);
        App app = appMapper.selectById(appId);
        String targetBranch = StrUtil.isBlank(branch) ? app.getDefaultBranch() : branch;
        String cacheKey = DevopsConst.REPO_CACHE_PREFIX + repo.getId() + ":commits:" + targetBranch;
        Object cached = RedisUtil.get(cacheKey);
        if (cached instanceof List<?> list) {
            return (List<CommitVO>) list;
        }
        GitProvider provider = gitProviderFactory.get(repo.getType());
        List<CommitVO> commits = provider.listCommits(repo.getUrl(), repoService.decryptToken(repo), targetBranch, 30);
        RedisUtil.set(cacheKey, commits, 60);
        return commits;
    }

    @Override
    public boolean bind(AppRepoBindDTO body) {
        App app = appMapper.selectById(body.getAppId());
        if (app == null) {
            throw new ServiceException("应用不存在");
        }
        if (body.getRepoId() == null) {
            app.setRepoId(null);
            return appMapper.updateById(app) > 0;
        }
        Repo repo = repoMapper.selectById(body.getRepoId());
        if (repo == null) {
            throw new ServiceException(DevopsError.REPO_NOT_BOUND, "代码源不存在");
        }
        app.setRepoId(repo.getId());
        if (StrUtil.isBlank(app.getDefaultBranch())) {
            app.setDefaultBranch(StrUtil.isBlank(repo.getDefaultBranch()) ? "main" : repo.getDefaultBranch());
        }
        return appMapper.updateById(app) > 0;
    }

    @Override
    public WebhookVO generateWebhook(Long appId) {
        App app = appMapper.selectById(appId);
        if (app == null) {
            throw new ServiceException("应用不存在");
        }
        Repo repo = requireRepo(appId);
        RepoTypeEnum type = RepoTypeEnum.of(repo.getType());
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        String secret = HexFormat.of().formatHex(bytes);
        app.setWebhookCipher(cipherTemplate.encrypt(secret));
        appMapper.updateById(app);
        WebhookVO vo = new WebhookVO();
        vo.setUrl(properties.getGatewayBaseUrl() + "/thops-devops/api/webhook/" + app.getCode());
        vo.setSecret(secret);
        vo.setVerifyHint(switch (type) {
            case GITHUB -> "GitHub：X-Hub-Signature-256 = sha256=HMAC-SHA256(secret, body)";
            case GITEE -> "Gitee：X-Gitee-Token 与密钥一致";
            case GITLAB -> "GitLab：X-Gitlab-Token 与密钥一致";
        });
        return vo;
    }

    private Repo requireRepo(Long appId) {
        App app = appMapper.selectById(appId);
        if (app == null) {
            throw new ServiceException("应用不存在");
        }
        if (app.getRepoId() == null) {
            throw new ServiceException(DevopsError.REPO_NOT_BOUND, "应用尚未绑定代码源");
        }
        Repo repo = repoMapper.selectById(app.getRepoId());
        if (repo == null) {
            throw new ServiceException(DevopsError.REPO_NOT_BOUND, "绑定的代码源不存在");
        }
        if (StrUtil.isBlank(repo.getUrl())) {
            throw new ServiceException(DevopsError.REPO_NOT_BOUND, "代码源地址为空");
        }
        return repo;
    }
}
