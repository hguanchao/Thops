package com.th.system.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 用户 IM 标识（服务间内部使用）
 *
 * <p>oauthId 作为企微/钉钉 userid，供 devops 通知渠道按应用成员解析接收人。
 */
@Data
@Schema(description = "用户 IM 标识")
public class UserImVO implements Serializable {

    @Schema(description = "用户id")
    private Long id;

    @Schema(description = "用户账号")
    private String account;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "IM userid，取自 oauthId")
    private String imUserId;

    public static UserImVO of(Long id, String account, String nickname, String imUserId) {
        UserImVO vo = new UserImVO();
        vo.setId(id);
        vo.setAccount(account);
        vo.setNickname(nickname);
        vo.setImUserId(imUserId);
        return vo;
    }
}
