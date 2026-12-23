package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 验证码频控。 */
@Getter
@Builder
public class AuthLimitsVO {

    /** 短信频控。 */
    private final AuthChannelLimitsVO sms;

    /** 邮箱验证码频控。 */
    private final AuthChannelLimitsVO email;
}
