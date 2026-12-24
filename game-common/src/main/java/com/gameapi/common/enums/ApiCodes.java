package com.gameapi.common.enums;

/** 稳定的接口结果码。 */
public enum ApiCodes {
    /** 成功。 */
    OK,
    /** 缺少客户端头。 */
    MISSING_CLIENT_HEADER,
    /** 客户端平台非法。 */
    INVALID_PLATFORM,
    /** 未授权。 */
    UNAUTHORIZED,
    /** 已登录但无权限。 */
    FORBIDDEN,
    /** Token 已过期。 */
    TOKEN_EXPIRED,
    /** 请求不合法。 */
    BAD_REQUEST,
    /** 资源不存在。 */
    NOT_FOUND,
    /** 方法不允许。 */
    METHOD_NOT_ALLOWED,
    /** 媒体类型不支持。 */
    UNSUPPORTED_MEDIA_TYPE,
    /** 资源冲突。 */
    CONFLICT,
    /** 钱包摘要读取失败。 */
    WALLET_SUMMARY_FAILED,
    /** 钱包账户不存在。 */
    WALLET_ACCOUNT_NOT_FOUND,
    /** 钱包账户状态不可用。 */
    WALLET_ACCOUNT_STATUS_INVALID,
    /** 可用余额不足。 */
    INSUFFICIENT_BALANCE,
    /** 冻结记录不存在。 */
    HOLD_NOT_FOUND,
    /** 释放金额超过剩余锁定。 */
    RELEASE_EXCEEDS_HOLD,
    /** 同一幂等键与首次请求不一致。 */
    IDEMPOTENCY_CONFLICT,
    /** 验证码仍在冷却期。 */
    CODE_COOLDOWN,
    /** 验证码发送达到频控上限。 */
    CODE_RATE_LIMITED,
    /** 对应登录或注册方式已关闭。 */
    CODE_METHOD_DISABLED,
    /** 验证码错误、过期、作废或不匹配。 */
    CODE_INVALID,
    /** 验证码发送通道失败。 */
    CODE_SEND_FAILED,
    /** 验证码存储不可用。 */
    CODE_STORE_UNAVAILABLE,
    /** 注册请求携带了密码。 */
    REGISTER_PASSWORD_FORBIDDEN,
    /** 未勾选注册协议。 */
    REGISTER_AGREEMENT_REQUIRED,
    /** 协议版本不是当前已发布版本。 */
    REGISTER_AGREEMENT_MISMATCH,
    /** 注册校验令牌无效、过期、已使用或场景目标不匹配。 */
    REGISTER_TOKEN_INVALID,
    /** 手机号已注册。 */
    PHONE_EXISTS,
    /** 邮箱已注册。 */
    EMAIL_EXISTS,
    /** 未预期内部错误。 */
    INTERNAL_ERROR
}
