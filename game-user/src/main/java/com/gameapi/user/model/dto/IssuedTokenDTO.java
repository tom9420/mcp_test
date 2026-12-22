package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 签发登录 Token 后的传输对象。 */
@Getter
@Builder
public class IssuedTokenDTO {

    /** 用户 ID。 */
    private final long userId;

    /** 访问 Token。 */
    private final String token;
}
