package com.th.devops.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.th.devops.api.dto.KbAskDTO;
import com.th.devops.api.dto.KbDocumentDTO;
import com.th.devops.api.dto.query.KbDocumentQuery;
import com.th.devops.api.vo.KbAnswerVO;
import com.th.devops.api.vo.KbDocumentVO;

import java.util.List;

/**
 * 知识库服务
 */
public interface IKbService {

    IPage<KbDocumentVO> pageList(KbDocumentQuery query);

    List<KbDocumentVO> listAll();

    boolean save(KbDocumentDTO body);

    boolean delete(List<Long> ids);

    KbAnswerVO ask(KbAskDTO body);
}
