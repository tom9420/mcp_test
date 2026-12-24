package com.gameapi.user.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.LoginMessages;
import com.gameapi.common.enums.VerifyCodeMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;

/** 公开登录的稳定失败映射。 */
public final class LoginFaults {

    private LoginFaults() {
        // 禁止实例化。
    }

    /**
     * 校验令牌无效。
     *
     * @return 400 异常
     */
    public static ApiException tokenInvalid() {
        return bad(ApiCodes.LOGIN_TOKEN_INVALID, LoginMessages.LOGIN_TOKEN_INVALID);
    }

    /**
     * 账号尚未注册。
     *
     * @return 400 异常
     */
    public static ApiException accountNotFound() {
        return bad(ApiCodes.LOGIN_ACCOUNT_NOT_FOUND, LoginMessages.LOGIN_ACCOUNT_NOT_FOUND);
    }

    /**
     * 邮箱或密码不正确。
     *
     * @return 400 异常
     */
    public static ApiException passwordInvalid() {
        return bad(ApiCodes.LOGIN_PASSWORD_INVALID, LoginMessages.LOGIN_PASSWORD_INVALID);
    }

    /**
     * 尚未设置密码。
     *
     * @return 400 异常
     */
    public static ApiException passwordNotSet() {
        return bad(ApiCodes.LOGIN_PASSWORD_NOT_SET, LoginMessages.LOGIN_PASSWORD_NOT_SET);
    }

    /**
     * 密码登录已锁定。
     *
     * @return 400 异常
     */
    public static ApiException passwordLocked() {
        return bad(ApiCodes.LOGIN_PASSWORD_LOCKED, LoginMessages.LOGIN_PASSWORD_LOCKED);
    }

    /**
     * 账户不可登录。
     *
     * @return 400 异常
     */
    public static ApiException accountDisabled() {
        return bad(ApiCodes.LOGIN_ACCOUNT_DISABLED, LoginMessages.LOGIN_ACCOUNT_DISABLED);
    }

    /**
     * 登录方式关闭。
     *
     * @return 400 异常
     */
    public static ApiException methodDisabled() {
        return new ApiException(
                ApiCodes.CODE_METHOD_DISABLED,
                VerifyCodeMessages.CODE_METHOD_DISABLED.text(),
                HttpURLConnection.HTTP_BAD_REQUEST);
    }

    /**
     * 存储不可用。
     *
     * @param cause 原始失败
     * @return 503 异常
     */
    public static ApiException storeUnavailable(RuntimeException cause) {
        return VerifyCodeFaults.storeUnavailable(cause);
    }

    static ApiException bad(ApiCodes code, LoginMessages message) {
        return new ApiException(code, message.text(), HttpURLConnection.HTTP_BAD_REQUEST);
    }
}
