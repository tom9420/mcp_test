package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 绑定手机号命令。 */
@Getter
@Builder
public class PhoneBindCommandDTO {

    /** 当前登录用户。 */
    private final long userId;

    /** 手机号。 */
    private final String phone;

    /** 国家码。 */
    private final String countryCode;

    /** 一次性校验令牌。 */
    private final String verifyToken;

    /** 回跳地址，可空。 */
    private final String returnUrl;
}
