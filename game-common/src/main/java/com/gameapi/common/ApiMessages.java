package com.gameapi.common;

/** 共享接口错误文案，避免重复硬编码。 */
public enum ApiMessages {
    /** 缺少登录 Token。 */
    MISSING_TOKEN("missing token"),
    /** Token 非法。 */
    INVALID_TOKEN("invalid token"),
    /** Token 已过期。 */
    TOKEN_EXPIRED("token expired"),
    /** 用户不存在。 */
    USER_NOT_FOUND("user not found"),
    /** 钱包账户不存在。 */
    WALLET_ACCOUNT_NOT_FOUND("wallet account not found"),
    /** 内部 Token 缺失或非法。 */
    INVALID_INTERNAL_TOKEN("missing or invalid internal token"),
    /** 资源不存在。 */
    NOT_FOUND("not found"),
    /** 内部错误。 */
    INTERNAL_ERROR("internal error"),
    /** 登录名必填。 */
    LOGIN_NAME_REQUIRED("loginName is required"),
    /** 登录名已存在。 */
    LOGIN_NAME_EXISTS("login name already exists"),
    /** userId 非法。 */
    INVALID_USER_ID("userId must be a positive integer"),
    /** ttlSeconds 非法。 */
    INVALID_TTL_SECONDS("ttlSeconds must be an integer between 1 and 86400"),
    /** 请求不合法。 */
    BAD_REQUEST("bad request"),
    /** 资源冲突。 */
    CONFLICT("conflict"),
    /** 币种非法。 */
    INVALID_CURRENCY("currency must be GC or SC"),
    /** 钱包摘要失败。 */
    WALLET_SUMMARY_FAILED("wallet summary failed"),
    /** 切币种不得兑换余额。 */
    CURRENCY_SWITCH_NO_CONVERT("currency switch must not convert balances"),
    /** 缺少客户端头。 */
    MISSING_CLIENT_HEADER("X-Client-Platform, X-App-Version and X-Device-Id are required"),
    /** 客户端平台非法。 */
    INVALID_PLATFORM("X-Client-Platform must be h5, android or ios"),
    /** UTC+0 时区标识。 */
    TIMEZONE_UTC0("UTC+0");

    /** 对外文案。 */
    private final String messageText;

    ApiMessages(String messageText) {
        this.messageText = messageText;
    }

    /**
     * 返回对外文案。
     *
     * @return 文案
     */
    public String text() {
        return messageText;
    }
}
