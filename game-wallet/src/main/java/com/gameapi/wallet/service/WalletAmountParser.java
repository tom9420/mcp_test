package com.gameapi.wallet.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.enums.WalletCurrency;
import com.gameapi.common.exception.ApiException;
import com.gameapi.wallet.constant.WalletFundsLimits;
import java.math.BigDecimal;
import java.net.HttpURLConnection;

/** 将接口金额解析为最小单位，并校验 GC 整数与 SC 两位。 */
public final class WalletAmountParser {

    private WalletAmountParser() {
        // 禁止实例化。
    }

    /**
     * 解析非负金额。
     *
     * @param currency 币种
     * @param amount 原始金额
     * @return 最小单位
     */
    public static long toMinorUnits(WalletCurrency currency, BigDecimal amount) {
        requirePresent(currency, amount);
        requireNonNegative(amount);
        int maxScale = WalletFundsLimits.scaleOf(currency);
        requireScale(amount, maxScale);
        return convert(currency, amount, maxScale);
    }

    private static void requirePresent(WalletCurrency currency, BigDecimal amount) {
        if (currency == null || amount == null) {
            throw invalidAmount();
        }
    }

    private static void requireNonNegative(BigDecimal amount) {
        if (amount.signum() < 0) {
            throw invalidAmount();
        }
    }

    private static void requireScale(BigDecimal amount, int maxScale) {
        if (amount.scale() > maxScale) {
            throw invalidAmount();
        }
    }

    private static long convert(WalletCurrency currency, BigDecimal amount, int maxScale) {
        BigDecimal normalized = amount.setScale(maxScale);
        try {
            if (currency == WalletCurrency.GC) {
                return normalized.longValueExact();
            }
            return normalized.movePointRight(WalletFundsLimits.SC_SCALE).longValueExact();
        } catch (ArithmeticException ex) {
            ApiException invalid = invalidAmount();
            invalid.initCause(ex);
            throw invalid;
        }
    }

    private static ApiException invalidAmount() {
        return new ApiException(
                ApiCodes.BAD_REQUEST, ApiMessages.INVALID_AMOUNT.text(), HttpURLConnection.HTTP_BAD_REQUEST);
    }
}
