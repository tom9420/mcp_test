package com.gameapi.common;

/**
 * Shared API error messages. Keep literals in one place.
 */
public final class ApiMessages {

    public static final String MISSING_TOKEN = "missing token";
    public static final String USER_NOT_FOUND = "user not found";
    public static final String WALLET_ACCOUNT_NOT_FOUND = "wallet account not found";
    public static final String INVALID_INTERNAL_TOKEN = "missing or invalid internal token";
    public static final String NOT_FOUND = "not found";
    public static final String INTERNAL_ERROR = "internal error";
    public static final String LOGIN_NAME_REQUIRED = "loginName is required";
    public static final String LOGIN_NAME_EXISTS = "login name already exists";
    public static final String INVALID_USER_ID = "userId must be a positive integer";
    public static final String INVALID_TTL_SECONDS = "ttlSeconds must be an integer between 1 and 86400";
    public static final String BAD_REQUEST = "bad request";
    public static final String CONFLICT = "conflict";

    private ApiMessages() {
    }
}
