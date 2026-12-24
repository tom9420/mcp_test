package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 邮箱验证码登录命令。 */
@Getter
@Builder
public class EmailCodeLoginCommandDTO {

    /** 邮箱。 */
    private final String email;

    /** 一次性校验令牌。 */
    private final String verifyToken;

    /** 设备号。 */
    private final String deviceId;

    /** 客户端平台。 */
    private final String platform;

    /** 已发布登录策略。 */
    private final LoginPolicyDTO policy;
}
