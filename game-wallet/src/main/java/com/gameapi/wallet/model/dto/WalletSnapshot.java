package com.gameapi.wallet.model.dto;

import com.gameapi.common.enums.WalletCurrency;
import lombok.Getter;

/** 内存或已加载的钱包视图。金额保持最小单位。 GC 最小单位为 1 GC，SC 最小单位为 0.01 SC。 */
@Getter
public final class WalletSnapshot {

    /** 用户 ID。 */
    private final long userId;

    /** GC 可用余额。 */
    private final long gcAvailable;

    /** SC 可用余额。 */
    private final long scAvailable;

    /** 锁定 SC。 */
    private final long lockedSc;

    /** 当前展示币种。 */
    private final WalletCurrency currentCurrency;

    /**
     * 构造钱包快照。
     *
     * @param userId 用户 ID
     * @param gcAvailable GC 可用余额
     * @param scAvailable SC 可用余额
     * @param lockedSc 锁定 SC
     * @param currentCurrency 当前展示币种
     */
    public WalletSnapshot(
            long userId, long gcAvailable, long scAvailable, long lockedSc, WalletCurrency currentCurrency) {
        this.userId = userId;
        this.gcAvailable = gcAvailable;
        this.scAvailable = scAvailable;
        this.lockedSc = lockedSc;
        this.currentCurrency = currentCurrency;
    }
}
