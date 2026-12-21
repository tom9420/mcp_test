package com.gameapi.wallet;

import com.gameapi.common.ApiMessages;
import com.gameapi.common.WalletCurrencies;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Internal seed store for tests and local acceptance without MySQL.
 */
public final class InMemoryWalletStore implements WalletStore {

    private final Map<Long, WalletSnapshot> wallets = new ConcurrentHashMap<>();
    private volatile boolean failReads;

    public void setFailReads(boolean failReads) {
        this.failReads = failReads;
    }

    @Override
    public WalletSnapshot openIfAbsent(long userId) {
        return wallets.computeIfAbsent(userId,
                id -> new WalletSnapshot(id, 0L, 0L, 0L, WalletCurrencies.GC));
    }

    @Override
    public WalletSnapshot load(long userId) {
        if (failReads) {
            throw new IllegalStateException("wallet summary unavailable");
        }
        WalletSnapshot snapshot = wallets.get(userId);
        if (snapshot == null) {
            throw new IllegalStateException(ApiMessages.WALLET_ACCOUNT_NOT_FOUND);
        }
        return snapshot;
    }

    @Override
    public WalletSnapshot switchCurrency(long userId, String currency) {
        WalletSnapshot current = load(userId);
        WalletSnapshot next = new WalletSnapshot(
                userId,
                current.getGcAvailable(),
                current.getScAvailable(),
                current.getLockedSc(),
                currency);
        wallets.put(userId, next);
        return next;
    }
}
