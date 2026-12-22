package com.gameapi.boot.api.support;

import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.enums.WalletCurrency;
import com.gameapi.wallet.model.dto.WalletSnapshot;
import com.gameapi.wallet.service.WalletStore;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 测试用内存钱包存储。 */
public final class InMemoryWalletStore implements WalletStore {

    private final Map<Long, WalletSnapshot> wallets = new ConcurrentHashMap<>();
    private volatile boolean failReads;

    /**
     * 设置是否模拟读失败。
     *
     * @param failReads true 时后续读取抛错
     */
    public void setFailReads(boolean failReads) {
        this.failReads = failReads;
    }

    /**
     * 若不存在则开通零余额钱包。
     *
     * @param userId 用户 ID
     * @return 钱包快照
     */
    @Override
    public WalletSnapshot openIfAbsent(long userId) {
        return wallets.computeIfAbsent(userId, id -> new WalletSnapshot(id, 0L, 0L, 0L, WalletCurrency.GC));
    }

    /**
     * 读取钱包快照。
     *
     * @param userId 用户 ID
     * @return 钱包快照
     */
    @Override
    public WalletSnapshot load(long userId) {
        if (failReads) {
            throw new IllegalStateException(ApiMessages.WALLET_SUMMARY_FAILED.text());
        }
        WalletSnapshot snapshot = wallets.get(userId);
        if (snapshot == null) {
            throw new IllegalStateException(ApiMessages.WALLET_ACCOUNT_NOT_FOUND.text());
        }
        return snapshot;
    }

    /**
     * 切换展示币种。
     *
     * @param userId 用户 ID
     * @param currency 目标币种
     * @return 更新后的快照
     */
    @Override
    public WalletSnapshot switchCurrency(long userId, WalletCurrency currency) {
        WalletSnapshot current = load(userId);
        WalletSnapshot next = new WalletSnapshot(
                userId, current.getGcAvailable(), current.getScAvailable(), current.getLockedSc(), currency);
        wallets.put(userId, next);
        return next;
    }

    /**
     * 覆盖内存快照，仅供测试资金动作写回。
     *
     * @param snapshot 新快照
     */
    public void replace(WalletSnapshot snapshot) {
        wallets.put(snapshot.getUserId(), snapshot);
    }
}
