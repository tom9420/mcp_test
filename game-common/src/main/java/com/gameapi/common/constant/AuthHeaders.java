package com.gameapi.common.constant;

/** 鉴权相关 HTTP 头。C 端客户端头见 {@link ClientHeaders}。 */
public final class AuthHeaders {

    /** Authorization 头。 */
    public static final String AUTHORIZATION = "Authorization";

    /** Bearer 前缀。 */
    public static final String BEARER_PREFIX = "Bearer ";

    /** 内部 Token 头。 */
    public static final String INTERNAL_TOKEN = "X-Internal-Token";

    /** 调账幂等键头。 */
    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";

    private AuthHeaders() {
        // 禁止实例化。
    }

    /**
     * 判断 Authorization 头是否带 Bearer 前缀。
     *
     * @param header Authorization 头
     * @return 带前缀时返回 true
     */
    public static boolean hasBearerPrefix(String header) {
        return header != null && header.regionMatches(0, BEARER_PREFIX, 0, BEARER_PREFIX.length());
    }
}
