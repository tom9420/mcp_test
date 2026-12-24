package com.gameapi.user.enums;

import java.util.Locale;

/** 登录后弹窗入口。 */
public enum PostLoginEntrySource {
    /** 首页。 */
    HOME,
    /** 充值。 */
    RECHARGE,
    /** 提现。 */
    WITHDRAW,
    /** 兑换入口。 */
    REDEEM;

    /**
     * 按请求值解析入口。
     *
     * @param raw 原始入口
     * @return 入口，非法时返回 null
     */
    public static PostLoginEntrySource fromRaw(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (PostLoginEntrySource item : values()) {
            if (item.name().equals(normalized)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 是否资金场景。
     *
     * @return 资金场景返回 true
     */
    public boolean funds() {
        return this != HOME;
    }
}
