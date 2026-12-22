package com.gameapi.common.enums;

/** 钱包展示与账户币种。GC 与 SC 不可互兑。 */
public enum WalletCurrency {
    /** 金币，最小单位 1。 */
    GC,
    /** 奖券，最小单位 0.01。 */
    SC;

    /**
     * 判断字符串是否为受支持币种。
     *
     * @param currency 币种代码
     * @return 受支持时返回 true
     */
    public static boolean isSupported(String currency) {
        if (currency == null) {
            return false;
        }
        for (WalletCurrency value : values()) {
            if (value.name().equals(currency)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 解析币种代码。
     *
     * @param currency 币种代码
     * @return 对应枚举
     */
    public static WalletCurrency fromCode(String currency) {
        if (!isSupported(currency)) {
            throw new IllegalArgumentException(ApiMessages.INVALID_CURRENCY.text());
        }
        return WalletCurrency.valueOf(currency);
    }
}
