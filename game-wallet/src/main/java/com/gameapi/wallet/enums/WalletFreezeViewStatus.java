package com.gameapi.wallet.enums;

import java.util.Locale;

/** 内部冻结明细的展示状态。 */
public enum WalletFreezeViewStatus {
    /** 仍有未释放金额。 */
    LOCKED,
    /** 已全部释放或本行是解冻记录。 */
    RELEASED;

    /**
     * 按请求值解析过滤状态。
     *
     * @param raw 原始状态
     * @return 状态，非法时返回 null
     */
    public static WalletFreezeViewStatus fromRaw(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim().toUpperCase(Locale.ROOT);
        for (WalletFreezeViewStatus status : values()) {
            if (status.name().equals(trimmed)) {
                return status;
            }
        }
        return null;
    }
}
