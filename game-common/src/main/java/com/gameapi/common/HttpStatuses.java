package com.gameapi.common;

/**
 * HTTP status codes used by API envelopes.
 */
public final class HttpStatuses {

    public static final int OK = 200;
    public static final int BAD_REQUEST = 400;
    public static final int UNAUTHORIZED = 401;
    public static final int NOT_FOUND = 404;
    public static final int CONFLICT = 409;
    public static final int INTERNAL_ERROR = 500;

    private HttpStatuses() {
    }
}
