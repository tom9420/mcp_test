package com.gameapi.common;

/**
 * Auth-related HTTP headers. C-end client headers stay in {@link ClientHeaders}.
 */
public final class AuthHeaders {

    public static final String AUTHORIZATION = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";
    public static final String INTERNAL_TOKEN = "X-Internal-Token";

    private AuthHeaders() {
    }
}
