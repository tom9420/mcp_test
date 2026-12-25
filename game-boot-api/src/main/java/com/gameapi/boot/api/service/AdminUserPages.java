package com.gameapi.boot.api.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;

/** 后台用户查询的分页边界。 */
final class AdminUserPages {

    private AdminUserPages() {
        // 禁止实例化。
    }

    static int page(Integer value, int defaultValue, int max) {
        int resolved = value == null ? defaultValue : value;
        if (resolved < 1 || resolved > max) {
            throw bad("page is invalid");
        }
        return resolved;
    }

    static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    static ApiException bad(String message) {
        return new ApiException(ApiCodes.BAD_REQUEST, message, HttpURLConnection.HTTP_BAD_REQUEST);
    }

    static ApiException bad(String message, Exception cause) {
        ApiException failed = bad(message);
        failed.initCause(cause);
        return failed;
    }
}
