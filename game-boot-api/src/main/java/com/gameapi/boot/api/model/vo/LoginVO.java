package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 手机或邮箱登录响应。 */
@Getter
@Builder
public class LoginVO {

    /** 访问 Token。 */
    private final String token;

    /** 脱敏用户信息。 */
    private final LoginUserInfoVO userInfo;
}
