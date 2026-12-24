package com.gameapi.user.service;

import com.gameapi.user.constant.BindLimits;

/** 校验并规范化绑定回跳地址。服务端不请求该地址。 */
public final class BindReturnUrl {

    private BindReturnUrl() {
        // 禁止实例化。
    }

    /**
     * 空值返回空串；非空时只接受站内相对路径。
     *
     * @param raw 原始回跳地址
     * @return 规范化回跳地址
     */
    public static String normalize(String raw) {
        if (isBlank(raw)) {
            return "";
        }
        String trimmed = raw.trim();
        requireValid(trimmed);
        return trimmed;
    }

    private static boolean isBlank(String raw) {
        return raw == null || raw.isBlank();
    }

    private static void requireValid(String trimmed) {
        if (trimmed.length() > BindLimits.RETURN_URL_MAX_LENGTH) {
            throw BindFaults.returnUrlInvalid();
        }
        if (!isRelativePath(trimmed) || containsControl(trimmed)) {
            throw BindFaults.returnUrlInvalid();
        }
    }

    private static boolean isRelativePath(String trimmed) {
        return trimmed.startsWith(BindLimits.RETURN_URL_PREFIX)
                && !trimmed.startsWith(BindLimits.RETURN_URL_PROTOCOL_RELATIVE);
    }

    private static boolean containsControl(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.isISOControl(value.charAt(i))) {
                return true;
            }
        }
        return false;
    }
}
