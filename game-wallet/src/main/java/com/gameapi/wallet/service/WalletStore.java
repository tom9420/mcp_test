package com.gameapi.wallet.service;

import com.gameapi.common.enums.WalletCurrency;
import com.gameapi.wallet.model.dto.WalletSnapshot;

/** 钱包持久化。生产 SQL 使用 wallet_xx 前缀。 */
public interface WalletStore {

    /**
     * 若不存在则开通零余额钱包。
     *
     * @param userId 用户 ID
     * @return 钱包快照
     */
    WalletSnapshot openIfAbsent(long userId);

    /**
     * 读取钱包快照。
     *
     * @param userId 用户 ID
     * @return 钱包快照
     */
    WalletSnapshot load(long userId);

    /**
     * 切换展示币种。
     *
     * @param userId 用户 ID
     * @param currency 目标币种
     * @return 更新后的快照
     */
    WalletSnapshot switchCurrency(long userId, WalletCurrency currency);
}
