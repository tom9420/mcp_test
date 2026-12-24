package com.gameapi.user.enums;

import java.util.Locale;

/** 账号限制落库状态与请求动作。 */
public enum UserRestrictionStatus {
    /** 施加限制。 */
    ACTIVE(1),
    /** 解除限制。 */
    LIFTED(2);

    private final int statusCode;

    UserRestrictionStatus(int statusCode) {
        this.statusCode = statusCode;
    }

    /**
     * 返回落库状态值。
     *
     * @return 状态码
     */
    public int code() {
        return statusCode;
    }

    /**
     * 按请求值解析动作。
     *
     * @param raw 原始状态
     * @return 动作，非法时返回 null
     */
    public static UserRestrictionStatus fromRaw(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim().toUpperCase(Locale.ROOT);
        for (UserRestrictionStatus status : values()) {
            if (status.name().equals(trimmed)) {
                return status;
            }
        }
        return null;
    }
}
