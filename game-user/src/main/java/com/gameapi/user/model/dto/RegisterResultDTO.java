package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 公开注册成功结果。 */
@Getter
@Builder
public class RegisterResultDTO {

    /** 用户 ID。 */
    private final long userId;

    /** 访问 Token。 */
    private final String token;

    /** 是否已设置密码。公开注册固定为 false。 */
    private final boolean passwordSet;
}
