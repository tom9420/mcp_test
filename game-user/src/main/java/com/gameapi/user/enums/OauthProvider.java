package com.gameapi.user.enums;

import java.util.Locale;

/** 第三方登录提供方。 */
public enum OauthProvider {
    /** 谷歌账号登录。 */
    GOOGLE,
    /** 脸书账号登录。 */
    FACEBOOK,
    /** 原推特账号登录。 */
    X,
    /** 抖音国际版账号登录。 */
    TIKTOK,
    /** 苹果账号登录，仅 iOS 可用。 */
    APPLE;

    /**
     * 按请求值解析提供方。
     *
     * @param raw 原始提供方
     * @return 提供方，非法时返回 null
     */
    public static OauthProvider fromRaw(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim().toUpperCase(Locale.ROOT);
        for (OauthProvider provider : values()) {
            if (provider.name().equals(trimmed)) {
                return provider;
            }
        }
        return null;
    }
}
