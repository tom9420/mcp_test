package com.gameapi.user.enums;

/** 登录注册设密接口的来源。 */
public enum EmailPasswordSource {
    /** 已登录后设置或修改密码。 */
    PROFILE,
    /** 未登录找回密码。 */
    RESET;

    /**
     * 按请求值解析来源。
     *
     * @param raw 原始来源
     * @return 来源，非法时返回 null
     */
    public static EmailPasswordSource fromRaw(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        for (EmailPasswordSource source : values()) {
            if (source.name().equalsIgnoreCase(trimmed)) {
                return source;
            }
        }
        return null;
    }
}
