package com.th.system.biz.wrapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.core.utils.StrUtil;
import com.th.common.jdbc.base.BaseEntityWrapper;
import com.th.system.api.dto.query.PostQuery;
import com.th.system.api.entity.Post;
import com.th.system.api.vo.PostVO;

public class PostWrapper extends BaseEntityWrapper<Post, PostVO> {
    public static PostWrapper build() {
        return new PostWrapper();
    }

    @Override
    public PostVO vo(Post entity) {
        return BeanUtil.copy(entity, PostVO.class);
    }

    public LambdaQueryWrapper<Post> lambda(PostQuery query) {
        String tenantId = query.getTenantId();
        String code = query.getCode();
        String name = query.getName();
        Integer status = query.getStatus();
        return Wrappers.<Post>lambdaQuery()
                .eq(StrUtil.isNotBlank(tenantId), Post::getTenantId, tenantId)
                .like(StrUtil.isNotBlank(code), Post::getCode, code)
                .like(StrUtil.isNotBlank(name), Post::getName, name)
                .eq(ObjUtil.isNotEmpty(status), Post::getStatus, status)
                .orderByAsc(Post::getSort).orderByDesc(Post::getCreateTime);
    }
}
