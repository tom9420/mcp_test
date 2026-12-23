package com.gameapi.user.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.enums.VerifyCodeMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;

/** 验证码接口的稳定失败映射。 */
public final class VerifyCodeFaults {

    private static final int HTTP_UNAVAILABLE = 503;

    private VerifyCodeFaults() {
        // 禁止实例化。
    }

    /**
     * 未登录。
     *
     * @return 401 异常
     */
    public static ApiException unauthorized() {
        return new ApiException(
                ApiCodes.UNAUTHORIZED, ApiMessages.MISSING_TOKEN.text(), HttpURLConnection.HTTP_UNAUTHORIZED);
    }

    /**
     * 冷却中。
     *
     * @return 400 异常
     */
    public static ApiException cooldown() {
        return new ApiException(
                ApiCodes.CODE_COOLDOWN, VerifyCodeMessages.CODE_COOLDOWN.text(), HttpURLConnection.HTTP_BAD_REQUEST);
    }

    /**
     * 验证码无效。
     *
     * @return 400 异常
     */
    public static ApiException invalid() {
        return new ApiException(
                ApiCodes.CODE_INVALID, VerifyCodeMessages.CODE_INVALID.text(), HttpURLConnection.HTTP_BAD_REQUEST);
    }

    /**
     * 达到频控上限。
     *
     * @return 400 异常
     */
    public static ApiException rateLimited() {
        return new ApiException(
                ApiCodes.CODE_RATE_LIMITED,
                VerifyCodeMessages.CODE_RATE_LIMITED.text(),
                HttpURLConnection.HTTP_BAD_REQUEST);
    }

    /**
     * 发送失败。
     *
     * @param cause 原始失败
     * @return 400 异常
     */
    public static ApiException sendFailed(RuntimeException cause) {
        ApiException failed = new ApiException(
                ApiCodes.CODE_SEND_FAILED,
                VerifyCodeMessages.CODE_SEND_FAILED.text(),
                HttpURLConnection.HTTP_BAD_REQUEST);
        failed.initCause(cause);
        return failed;
    }

    /**
     * 存储不可用。
     *
     * @param cause 原始失败
     * @return 503 异常
     */
    public static ApiException storeUnavailable(RuntimeException cause) {
        ApiException unavailable = new ApiException(
                ApiCodes.CODE_STORE_UNAVAILABLE, VerifyCodeMessages.CODE_STORE_UNAVAILABLE.text(), HTTP_UNAVAILABLE);
        unavailable.initCause(cause);
        return unavailable;
    }
}
