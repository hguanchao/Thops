package com.th.devops.biz.git;

import com.th.devops.api.enums.RepoTypeEnum;
import com.th.devops.biz.constant.DevopsError;
import com.th.common.core.exception.ServiceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 按代码源类型路由实现
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GitProviderFactory {

    private final List<GitProvider> providers;

    private Map<RepoTypeEnum, GitProvider> cache;

    /**
     * 取实现
     *
     * @param type 代码源类型编码
     * @return 实现
     */
    public GitProvider get(Integer type) {
        RepoTypeEnum typeEnum = RepoTypeEnum.of(type);
        if (typeEnum == null) {
            throw new ServiceException("不支持的代码源类型");
        }
        if (cache == null) {
            Map<RepoTypeEnum, GitProvider> map = new EnumMap<>(RepoTypeEnum.class);
            for (GitProvider provider : providers) {
                map.put(provider.type(), provider);
            }
            cache = map;
        }
        GitProvider provider = cache.get(typeEnum);
        if (provider == null) {
            throw new ServiceException(DevopsError.REPO_CONNECT, "代码源类型[" + typeEnum.getDesc() + "]未实现");
        }
        return provider;
    }
}
