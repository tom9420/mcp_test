package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 第三方登录响应。 */
@Getter
@Builder
public class OauthLoginVO {

    /** 访问 Token。 */
    private final String token;

    /** 手机号绑定状态。 */
    private final String bindPhoneStatus;

    /** 脱敏用户信息。 */
    private final LoginUserInfoVO userInfo;
}
