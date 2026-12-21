package com.gameapi.common;

/**
 * Stable API result codes.
 */
public final class ApiCodes {

    public static final String OK = "OK";
    public static final String MISSING_CLIENT_HEADER = "MISSING_CLIENT_HEADER";
    public static final String INVALID_PLATFORM = "INVALID_PLATFORM";
    public static final String UNAUTHORIZED = "UNAUTHORIZED";
    public static final String TOKEN_EXPIRED = "TOKEN_EXPIRED";
    public static final String BAD_REQUEST = "BAD_REQUEST";
    public static final String CONFLICT = "CONFLICT";
    public static final String WALLET_SUMMARY_FAILED = "WALLET_SUMMARY_FAILED";
    public static final String INTERNAL_ERROR = "INTERNAL_ERROR";

    private ApiCodes() {
    }
}
