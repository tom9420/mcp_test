package com.gameapi.user.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.RegisterMessages;
import com.gameapi.common.enums.VerifyCodeMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;

/** 公开注册的稳定失败映射。 */
public final class RegisterFaults {

    private RegisterFaults() {
        // 禁止实例化。
    }

    /**
     * 注册请求携带密码。
     *
     * @return 400 异常
     */
    public static ApiException passwordForbidden() {
        return bad(ApiCodes.REGISTER_PASSWORD_FORBIDDEN, RegisterMessages.REGISTER_PASSWORD_FORBIDDEN);
    }

    /**
     * 未勾选协议。
     *
     * @return 400 异常
     */
    public static ApiException agreementRequired() {
        return bad(ApiCodes.REGISTER_AGREEMENT_REQUIRED, RegisterMessages.REGISTER_AGREEMENT_REQUIRED);
    }

    /**
     * 协议版本不匹配。
     *
     * @return 400 异常
     */
    public static ApiException agreementMismatch() {
        return bad(ApiCodes.REGISTER_AGREEMENT_MISMATCH, RegisterMessages.REGISTER_AGREEMENT_MISMATCH);
    }

    /**
     * 校验令牌无效。
     *
     * @return 400 异常
     */
    public static ApiException tokenInvalid() {
        return bad(ApiCodes.REGISTER_TOKEN_INVALID, RegisterMessages.REGISTER_TOKEN_INVALID);
    }

    /**
     * 手机号已注册。
     *
     * @return 409 异常
     */
    public static ApiException phoneExists() {
        return new ApiException(
                ApiCodes.PHONE_EXISTS, RegisterMessages.PHONE_EXISTS.text(), HttpURLConnection.HTTP_CONFLICT);
    }

    /**
     * 邮箱已注册。
     *
     * @return 409 异常
     */
    public static ApiException emailExists() {
        return new ApiException(
                ApiCodes.EMAIL_EXISTS, RegisterMessages.EMAIL_EXISTS.text(), HttpURLConnection.HTTP_CONFLICT);
    }

    /**
     * 注册方式关闭。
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

    private static ApiException bad(ApiCodes code, RegisterMessages message) {
        return new ApiException(code, message.text(), HttpURLConnection.HTTP_BAD_REQUEST);
    }
}
