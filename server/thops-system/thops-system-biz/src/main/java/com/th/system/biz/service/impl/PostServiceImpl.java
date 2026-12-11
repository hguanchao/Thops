package com.th.system.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.constant.IntConst;
import com.th.common.core.exception.ServiceException;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.ObjUtil;
import com.th.common.jdbc.base.ServiceImpl;
import com.th.common.jdbc.provider.Page;
import com.th.system.api.dto.PostDTO;
import com.th.system.api.dto.query.PostQuery;
import com.th.system.api.entity.Post;
import com.th.system.api.vo.PostVO;
import com.th.system.biz.mapper.PostMapper;
import com.th.system.biz.service.IPostService;
import com.th.system.biz.wrapper.PostWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PostServiceImpl extends ServiceImpl<PostMapper, Post> implements IPostService {

    @Override
    public IPage<PostVO> pageList(PostQuery body) {
        PostWrapper wrapper = PostWrapper.build();
        IPage<Post> pages = page(Page.create(body), wrapper.lambda(body));
        return wrapper.pageVo(pages);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(PostDTO body) {
        Post post = BeanUtil.copy(body, Post.class);
        long count = count(Wrappers.<Post>lambdaQuery()
                .eq(Post::getCode, post.getCode())
                .ne(ObjUtil.isNotEmpty(post.getId()), Post::getId, post.getId()));
        if (count > IntConst.ZERO) {
            throw new ServiceException("岗位编码[" + post.getCode() + "]已存在");
        }
        return saveOrUpdate(post);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的岗位");
        }
        // 拦住已挂用户的岗位，删除后用户归属会悬空
        long userCount = baseMapper.selectUserCountByIds(ids);
        if (userCount > IntConst.ZERO) {
            throw new ServiceException("岗位下存在用户，请先调整用户所在岗位");
        }
        return removeByIds(ids);
    }
}
