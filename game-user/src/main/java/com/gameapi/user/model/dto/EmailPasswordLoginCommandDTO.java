package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 邮箱密码登录命令。 */
@Getter
@Builder
public class EmailPasswordLoginCommandDTO {

    /** 邮箱。 */
    private final String email;

    /** 明文密码。 */
    private final String password;

    /** 设备号。 */
    private final String deviceId;

    /** 客户端平台。 */
    private final String platform;

    /** 已发布登录策略。 */
    private final LoginPolicyDTO policy;
}
