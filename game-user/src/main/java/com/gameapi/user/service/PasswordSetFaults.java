package com.gameapi.user.service;

import com.gameapi.common.enums.PasswordApiCodes;
import com.gameapi.common.enums.PasswordMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;

/** 设置或找回邮箱密码的稳定失败映射。 */
public final class PasswordSetFaults {

    private PasswordSetFaults() {
        // 禁止实例化。
    }

    /**
     * 密码规则不符。
     *
     * @return 400 异常
     */
    public static ApiException ruleInvalid() {
        return bad(PasswordApiCodes.PASSWORD_RULE_INVALID, PasswordMessages.PASSWORD_RULE_INVALID);
    }

    /**
     * 确认密码不一致。
     *
     * @return 400 异常
     */
    public static ApiException confirmMismatch() {
        return bad(PasswordApiCodes.PASSWORD_CONFIRM_MISMATCH, PasswordMessages.PASSWORD_CONFIRM_MISMATCH);
    }

    /**
     * 校验令牌无效。
     *
     * @return 400 异常
     */
    public static ApiException tokenInvalid() {
        return bad(PasswordApiCodes.PASSWORD_TOKEN_INVALID, PasswordMessages.PASSWORD_TOKEN_INVALID);
    }

    /**
     * 来源非法。
     *
     * @return 400 异常
     */
    public static ApiException sourceInvalid() {
        return bad(PasswordApiCodes.PASSWORD_SOURCE_INVALID, PasswordMessages.PASSWORD_SOURCE_INVALID);
    }

    /**
     * 账号未绑定邮箱。
     *
     * @return 400 异常
     */
    public static ApiException emailRequired() {
        return bad(PasswordApiCodes.PASSWORD_EMAIL_REQUIRED, PasswordMessages.PASSWORD_EMAIL_REQUIRED);
    }

    /**
     * 邮箱与当前账号不一致。
     *
     * @return 400 异常
     */
    public static ApiException emailMismatch() {
        return bad(PasswordApiCodes.PASSWORD_EMAIL_MISMATCH, PasswordMessages.PASSWORD_EMAIL_MISMATCH);
    }

    /**
     * 未登录。
     *
     * @return 401 异常
     */
    public static ApiException unauthorized() {
        return VerifyCodeFaults.unauthorized();
    }

    /**
     * 验证码无效。
     *
     * @return 400 异常
     */
    public static ApiException codeInvalid() {
        return VerifyCodeFaults.invalid();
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

    private static ApiException bad(PasswordApiCodes code, PasswordMessages message) {
        return new ApiException(code, message.text(), HttpURLConnection.HTTP_BAD_REQUEST);
    }
}
