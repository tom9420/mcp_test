package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 手机号注册响应。 */
@Getter
@Builder
public class PhoneRegisterVO {

    /** 访问 Token。 */
    private final String token;

    /** 用户 ID。 */
    private final long userId;
}
