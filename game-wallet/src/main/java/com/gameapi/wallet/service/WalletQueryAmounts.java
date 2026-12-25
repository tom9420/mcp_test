package com.gameapi.wallet.service;

import com.gameapi.common.enums.WalletCurrency;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.wallet.enums.WalletLedgerDirection;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** 查询结果金额格式化与可用余额反推。 */
public final class WalletQueryAmounts {

    private WalletQueryAmounts() {
        // 禁止实例化。
    }

    /**
     * 按币种格式化最小单位金额。
     *
     * @param currency 币种
     * @param minor 最小单位
     * @return 展示字符串
     */
    public static String format(String currency, long minor) {
        if (WalletCurrency.GC.name().equals(currency)) {
            return WalletAmountFormat.gc(minor);
        }
        return WalletAmountFormat.sc(minor);
    }

    /**
     * 由变动后可用余额反推变动前可用余额。
     *
     * @param direction 方向码
     * @param amount 金额最小单位
     * @param availableAfter 变动后可用余额
     * @return 变动前可用余额
     */
    public static long balanceBefore(int direction, long amount, long availableAfter) {
        if (direction == WalletLedgerDirection.CREDIT.code() || direction == WalletLedgerDirection.RELEASE.code()) {
            return availableAfter - amount;
        }
        return availableAfter + amount;
    }

    /**
     * 将 UTC 本地时间格式化为带 Z 的 ISO-8601。
     *
     * @param createdAt 落库时间
     * @return UTC 字符串
     */
    public static String formatTime(LocalDateTime createdAt) {
        return UtcTimes.format(createdAt.toInstant(ZoneOffset.UTC));
    }
}
