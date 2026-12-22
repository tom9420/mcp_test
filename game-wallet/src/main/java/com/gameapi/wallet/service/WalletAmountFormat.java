package com.gameapi.wallet.service;

import com.gameapi.wallet.constant.WalletFundsLimits;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** 将最小单位金额格式化为 GC 整数或 SC 两位小数。 */
public final class WalletAmountFormat {

    private WalletAmountFormat() {
        // 禁止实例化。
    }

    /**
     * 格式化 GC。
     *
     * @param amount GC 数量
     * @return 整数字符串
     */
    public static String gc(long amount) {
        return Long.toString(amount);
    }

    /**
     * 格式化 SC。
     *
     * @param minorUnits SC 最小单位
     * @return 两位小数字符串
     */
    public static String sc(long minorUnits) {
        return BigDecimal.valueOf(minorUnits, WalletFundsLimits.SC_SCALE)
                .setScale(WalletFundsLimits.SC_SCALE, RoundingMode.UNNECESSARY)
                .toPlainString();
    }
}
