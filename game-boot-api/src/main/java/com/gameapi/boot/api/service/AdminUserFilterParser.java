package com.gameapi.boot.api.service;

import com.gameapi.common.enums.AccountStatus;
import com.gameapi.user.enums.OauthProvider;
import com.gameapi.user.enums.RegisterMethod;
import java.util.Locale;

/** 解析后台用户列表的状态与方式过滤。 */
final class AdminUserFilterParser {

    private AdminUserFilterParser() {
        // 禁止实例化。
    }

    static Integer parseStatus(String status) {
        String raw = AdminUserPages.blankToNull(status);
        if (raw == null) {
            return null;
        }
        if (AccountStatus.NORMAL.name().equalsIgnoreCase(raw)) {
            return AccountStatus.NORMAL.code();
        }
        try {
            return Integer.valueOf(raw);
        } catch (NumberFormatException ex) {
            throw AdminUserPages.bad("status is invalid", ex);
        }
    }

    static String parseRegisterMethod(String raw) {
        String value = AdminUserPages.blankToNull(raw);
        if (value == null) {
            return null;
        }
        String upper = value.toUpperCase(Locale.ROOT);
        for (RegisterMethod method : RegisterMethod.values()) {
            if (method.name().equals(upper)) {
                return upper;
            }
        }
        throw AdminUserPages.bad("registerMethod is invalid");
    }

    static String parseBoundMethod(String raw) {
        String value = AdminUserPages.blankToNull(raw);
        if (value == null) {
            return null;
        }
        String upper = value.toUpperCase(Locale.ROOT);
        if (RegisterMethod.PHONE.name().equals(upper)
                || RegisterMethod.EMAIL.name().equals(upper)) {
            return upper;
        }
        if (OauthProvider.fromRaw(upper) != null) {
            return upper;
        }
        throw AdminUserPages.bad("boundMethod is invalid");
    }
}
