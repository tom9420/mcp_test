package com.gameapi.user.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.LoginMessages;
import com.gameapi.common.exception.ApiException;

/** 第三方登录的稳定失败映射。 */
public final class OauthLoginFaults {

    private OauthLoginFaults() {
        // 禁止实例化。
    }

    /**
     * 第三方校验失败。
     *
     * @return 400 异常
     */
    public static ApiException oauthInvalid() {
        return LoginFaults.bad(ApiCodes.LOGIN_OAUTH_INVALID, LoginMessages.LOGIN_OAUTH_INVALID);
    }

    /**
     * 第三方提供方非法。
     *
     * @return 400 异常
     */
    public static ApiException oauthProviderInvalid() {
        return LoginFaults.bad(ApiCodes.BAD_REQUEST, LoginMessages.LOGIN_OAUTH_PROVIDER_INVALID);
    }
}
