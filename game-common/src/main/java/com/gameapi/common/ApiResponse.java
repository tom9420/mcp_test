package com.gameapi.common;

import lombok.Getter;

/**
 * Unified JSON envelope. {@code serverTime} is always UTC+0.
 */
@Getter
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
        return new ApiResponse<>(ApiCodes.OK, ApiFields.SUCCESS_MESSAGE, data, UtcTimes.nowIso());
    }

    public static <T> ApiResponse<T> error(String code, String message) {
        return new ApiResponse<>(code, message, null, UtcTimes.nowIso());
    }
}
