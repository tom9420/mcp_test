package com.gameapi.boot.api.web;

import lombok.Builder;
import lombok.Getter;

/** 签发 Token 响应。 */
@Getter
@Builder
public class IssuedTokenVO {

    /** 用户 ID。 */
    private final long userId;

    /** 访问 Token。 */
    private final String token;
}
