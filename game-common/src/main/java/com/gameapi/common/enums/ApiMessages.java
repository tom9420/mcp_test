package com.gameapi.common.enums;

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
    /** 钱包账户状态不可用。 */
    WALLET_ACCOUNT_STATUS_INVALID("wallet account status is invalid"),
    /** 内部 Token 缺失或非法。 */
    INVALID_INTERNAL_TOKEN("missing or invalid internal token"),
    /** 资源不存在。 */
    NOT_FOUND("not found"),
    /** 方法不允许。 */
    METHOD_NOT_ALLOWED("method not allowed"),
    /** 媒体类型不支持。 */
    UNSUPPORTED_MEDIA_TYPE("unsupported media type"),
    /** 内部错误。 */
    INTERNAL_ERROR("internal error"),
    /** 登录名必填。 */
    LOGIN_NAME_REQUIRED("loginName is required"),
    /** 登录名已存在。 */
    LOGIN_NAME_EXISTS("login name already exists"),
    /** 请求不合法。 */
    BAD_REQUEST("bad request"),
    /** 资源冲突。 */
    CONFLICT("conflict"),
    /** 币种非法。 */
    INVALID_CURRENCY("currency must be GC or SC"),
    /** 钱包摘要失败。 */
    WALLET_SUMMARY_FAILED("wallet summary failed"),
    /** 金额非法。 */
    INVALID_AMOUNT("amount is invalid for currency"),
    /** 可用余额不足。 */
    INSUFFICIENT_BALANCE("insufficient available balance"),
    /** 冻结记录不存在。 */
    HOLD_NOT_FOUND("hold not found"),
    /** 释放金额超过剩余锁定。 */
    RELEASE_EXCEEDS_HOLD("release amount exceeds remaining hold"),
    /** 同一幂等键与首次请求不一致。 */
    IDEMPOTENCY_CONFLICT("idempotency key conflicts with the first request"),
    /** 释放原因必填。 */
    REASON_REQUIRED("reason is required"),
    /** 释放幂等键必填。 */
    IDEMPOTENCY_KEY_REQUIRED("idempotency_key is required"),
    /** 切币种不得兑换余额。 */
    CURRENCY_SWITCH_NO_CONVERT("currency switch must not convert balances"),
    /** 缺少客户端头。 */
    MISSING_CLIENT_HEADER("X-Client-Platform, X-App-Version and X-Device-Id are required"),
    /** 客户端平台非法。 */
    INVALID_PLATFORM("X-Client-Platform must be h5, android or ios"),
    /** UTC+0 时区标识。 */
    TIMEZONE_UTC0("UTC+0");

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
