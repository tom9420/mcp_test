package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 第三方登录命令。 */
@Getter
@Builder
public class OauthLoginCommandDTO {

    /** 提供方。 */
    private final String provider;

    /** 授权码，可空。 */
    private final String authCode;

    /** 平台令牌，可空。 */
    private final String token;

    /** 设备号。 */
    private final String deviceId;

    /** 客户端平台。 */
    private final String platform;

    /** 已发布登录策略。 */
    private final LoginPolicyDTO policy;
}
