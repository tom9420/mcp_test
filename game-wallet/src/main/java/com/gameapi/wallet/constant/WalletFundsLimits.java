package com.gameapi.wallet.constant;

import com.gameapi.common.enums.WalletCurrency;

/** 钱包资金字段长度与金额精度上限，对齐已建表结构。 */
public final class WalletFundsLimits {

    /** 幂等键最大长度。 */
    public static final int IDEM_KEY_MAX = 128;

    /** 业务单号最大长度。 */
    public static final int BIZ_ID_MAX = 64;

    /** 释放原因最大长度，对齐 reason 列。 */
    public static final int REASON_MAX = 64;

    /** SC 小数位数。 */
    public static final int SC_SCALE = 2;

    /** GC 小数位数。 */
    public static final int GC_SCALE = 0;

    /** 零金额最小单位。 */
    public static final long ZERO_AMOUNT = 0L;

    /** 条件更新成功时期望影响的行数。 */
    public static final int SINGLE_ROW = 1;

    /** hold 幂等键后缀。 */
    public static final String HOLD_IDEM_SUFFIX = ":hold";

    private WalletFundsLimits() {
        // 禁止实例化。
    }

    /**
     * 返回币种对应的小数位数。
     *
     * @param currency 币种
     * @return 小数位数
     */
    public static int scaleOf(WalletCurrency currency) {
        if (currency == WalletCurrency.GC) {
            return GC_SCALE;
        }
        return SC_SCALE;
    }

    /**
     * 判断业务键非空且不超过上限。
     *
     * @param value 业务键
     * @param maxLen 最大长度
     * @return 合法时返回 true
     */
    public static boolean withinLimit(String value, int maxLen) {
        return value != null && !value.isBlank() && value.length() <= maxLen;
    }
}
