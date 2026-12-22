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
    /** 未预期内部错误。 */
    INTERNAL_ERROR
}
