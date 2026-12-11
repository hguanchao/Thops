package com.th.common.core.dto;

import lombok.Data;

/**
 * 登录审计
 */
@Data
public class LoginAuditDTO {

    private String account;

    private Long userId;

    private Boolean success;

    private String ip;
}
