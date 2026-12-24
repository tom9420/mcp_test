package com.gameapi.boot.api.support;

import com.gameapi.wallet.model.dto.WalletFreezeQueryDTO;
import com.gameapi.wallet.model.dto.WalletFreezeRowDTO;
import com.gameapi.wallet.service.WalletFreezeQueryStore;
import com.gameapi.wallet.service.WalletFundsStore;
import java.util.List;

/** 测试用内存冻结明细存储。 */
public final class InMemoryWalletFreezeQueryStore implements WalletFreezeQueryStore {

    private final WalletFundsStore walletFundsStore;

    /**
     * 构造内存冻结查询存储。
     *
     * @param walletFundsStore 资金存储
     */
    public InMemoryWalletFreezeQueryStore(WalletFundsStore walletFundsStore) {
        this.walletFundsStore = walletFundsStore;
    }

    @Override
    public List<WalletFreezeRowDTO> listHoldRelease(WalletFreezeQueryDTO query) {
        if (walletFundsStore instanceof InMemoryWalletFundsStore memory) {
            return memory.listHoldRelease(query);
        }
        return List.of();
    }
}
