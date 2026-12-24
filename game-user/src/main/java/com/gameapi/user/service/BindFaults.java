package com.gameapi.user.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.BindMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;

/** 绑定手机号与登录后弹窗的稳定失败映射。 */
public final class BindFaults {

    private BindFaults() {
        // 禁止实例化。
    }

    /**
     * 校验令牌无效。
     *
     * @return 400 异常
     */
    public static ApiException tokenInvalid() {
        return bad(ApiCodes.BIND_TOKEN_INVALID, BindMessages.BIND_TOKEN_INVALID);
    }

    /**
     * 当前账号已绑定手机号。
     *
     * @return 409 异常
     */
    public static ApiException alreadyBound() {
        return new ApiException(
                ApiCodes.PHONE_ALREADY_BOUND, BindMessages.PHONE_ALREADY_BOUND.text(), HttpURLConnection.HTTP_CONFLICT);
    }

    /**
     * 回跳地址非法。
     *
     * @return 400 异常
     */
    public static ApiException returnUrlInvalid() {
        return bad(ApiCodes.BAD_REQUEST, BindMessages.RETURN_URL_INVALID);
    }

    /**
     * 入口来源非法。
     *
     * @return 400 异常
     */
    public static ApiException entrySourceInvalid() {
        return bad(ApiCodes.BAD_REQUEST, BindMessages.ENTRY_SOURCE_INVALID);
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

    private static ApiException bad(ApiCodes code, BindMessages message) {
        return new ApiException(code, message.text(), HttpURLConnection.HTTP_BAD_REQUEST);
    }
}
