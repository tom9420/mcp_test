package com.gameapi.common.constant;

/** 鉴权相关 HTTP 头。C 端客户端头见 {@link ClientHeaders}。 */
public final class AuthHeaders {

    /** Authorization 头。 */
    public static final String AUTHORIZATION = "Authorization";

    /** Bearer 前缀。 */
    public static final String BEARER_PREFIX = "Bearer ";

    /** 内部 Token 头。 */
    public static final String INTERNAL_TOKEN = "X-Internal-Token";

    private AuthHeaders() {
        // 禁止实例化。
    }
}
