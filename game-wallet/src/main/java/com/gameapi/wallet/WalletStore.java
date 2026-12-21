package com.gameapi.wallet;

/**
 * Wallet persistence. Production SQL uses wallet_xx prefixes.
 */
public interface WalletStore {

    WalletSnapshot openIfAbsent(long userId);

    WalletSnapshot load(long userId);

    WalletSnapshot switchCurrency(long userId, String currency);
}
