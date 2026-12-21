package com.gameapi.wallet;

import lombok.Getter;

/**
 * In-memory or loaded wallet view. Amounts stay in minor units.
 * GC minor unit is 1 GC. SC minor unit is 0.01 SC.
 */
@Getter
public final class WalletSnapshot {

    private final long userId;
    private final long gcAvailable;
    private final long scAvailable;
    private final long lockedSc;
    private final String currentCurrency;

    public WalletSnapshot(long userId, long gcAvailable, long scAvailable, long lockedSc,
            String currentCurrency) {
        this.userId = userId;
        this.gcAvailable = gcAvailable;
        this.scAvailable = scAvailable;
        this.lockedSc = lockedSc;
        this.currentCurrency = currentCurrency;
    }
}
