package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 校验验证码响应。 */
@Getter
@Builder
public class AuthCodeVerifyVO {

    /** 一次性校验令牌。 */
    private final String verifyToken;
}
