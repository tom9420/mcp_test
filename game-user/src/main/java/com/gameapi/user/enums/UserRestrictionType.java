package com.gameapi.user.enums;

import java.util.Locale;

/** 账号限制类型。 */
public enum UserRestrictionType {
    /** 限制登录。 */
    LOGIN,
    /** 限制购买。 */
    PURCHASE,
    /** 限制提现。 */
    WITHDRAW,
    /** 限制游戏。 */
    GAME,
    /** 限制领奖。 */
    REWARD;

    /**
     * 按请求值解析限制类型。
     *
     * @param raw 原始类型
     * @return 类型，非法时返回 null
     */
    public static UserRestrictionType fromRaw(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim().toUpperCase(Locale.ROOT);
        for (UserRestrictionType type : values()) {
            if (type.name().equals(trimmed)) {
                return type;
            }
        }
        return null;
    }
}
