package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 手机验证码登录命令。 */
@Getter
@Builder
public class PhoneLoginCommandDTO {

    /** 手机号。 */
    private final String phone;

    /** 国家码。 */
    private final String countryCode;

    /** 一次性校验令牌。 */
    private final String verifyToken;

    /** 设备号。 */
    private final String deviceId;

    /** 客户端平台。 */
    private final String platform;

    /** 已发布登录策略。 */
    private final LoginPolicyDTO policy;
}
