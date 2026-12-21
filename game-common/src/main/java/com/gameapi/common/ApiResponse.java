package com.gameapi.common;

/**
 * Unified JSON envelope. {@code serverTime} is always UTC+0.
 */
public final class ApiResponse<T> {

    private final String code;
    private final String message;
    private final T data;
    private final String serverTime;

    public ApiResponse(String code, String message, T data, String serverTime) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.serverTime = serverTime;
    }

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(ApiCodes.OK, "success", data, UtcTimes.nowIso());
    }

    public static <T> ApiResponse<T> error(String code, String message) {
        return new ApiResponse<>(code, message, null, UtcTimes.nowIso());
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    public String getServerTime() {
        return serverTime;
    }
}
