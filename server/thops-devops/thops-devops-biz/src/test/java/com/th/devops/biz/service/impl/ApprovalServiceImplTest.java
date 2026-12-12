package com.th.devops.biz.service.impl;

import com.th.devops.api.entity.Approval;
import com.th.devops.api.enums.ApprovalStatusEnum;
import com.th.devops.biz.approval.ApprovalCardSender;
import com.th.devops.biz.insight.AuditService;
import com.th.devops.biz.mapper.AppMemberMapper;
import com.th.devops.biz.mapper.ApprovalMapper;
import com.th.devops.biz.config.DevopsProperties;
import com.th.devops.biz.service.INotifyService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApprovalServiceImplTest {

    @Mock
    private ApprovalMapper approvalMapper;
    @Mock
    private AppMemberMapper appMemberMapper;
    @Mock
    private ApprovalCardSender cardSender;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private INotifyService notifyService;
    @Mock
    private AuditService auditService;
    @Mock
    private DevopsProperties properties;
    @Mock
    private com.th.devops.biz.mapper.AppEnvMapper appEnvMapper;
    @InjectMocks
    private ApprovalServiceImpl service;

    @Test
    void expireRecordsHandleTimeAndComment() {
        Approval pending = new Approval();
        pending.setId(2L);
        pending.setStatus(ApprovalStatusEnum.PENDING.getCode());
        pending.setExpireAt(new Date(System.currentTimeMillis() - 1000));
        pending.setVersion(0);
        when(approvalMapper.selectList(any())).thenReturn(List.of(pending));

        service.expire();

        ArgumentCaptor<Approval> captor = ArgumentCaptor.forClass(Approval.class);
        verify(approvalMapper).updateById(captor.capture());
        Approval expired = captor.getValue();
        assertEquals(ApprovalStatusEnum.EXPIRED.getCode(), expired.getStatus());
        assertNotNull(expired.getHandleTime());
        assertTrue(expired.getComment().contains("系统自动过期"));
    }
}
