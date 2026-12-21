package com.gameapi.common;

/**
 * Wallet display and account currencies. GC and SC are not convertible.
 */
public final class WalletCurrencies {

    public static final String GC = "GC";
    public static final String SC = "SC";

    private WalletCurrencies() {
    }

    public static boolean isSupported(String currency) {
        return GC.equals(currency) || SC.equals(currency);
    }
}
