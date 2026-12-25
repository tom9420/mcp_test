package com.gameapi.wallet.service;

import com.gameapi.shard.context.WalletShardContext;
import com.gameapi.wallet.freeze.mapper.WalletFreezeQueryMapper;
import com.gameapi.wallet.model.dto.WalletFreezeQueryDTO;
import com.gameapi.wallet.model.dto.WalletFreezeRowDTO;
import java.util.List;

/** 在用户分片上下文中只读冻结明细。 */
public final class PlusWalletFreezeQueryStore implements WalletFreezeQueryStore {

    private final WalletFreezeQueryMapper freezeQueryMapper;

    /**
     * 构造冻结查询存储。
     *
     * @param freezeQueryMapper 冻结查询 Mapper
     */
    public PlusWalletFreezeQueryStore(WalletFreezeQueryMapper freezeQueryMapper) {
        this.freezeQueryMapper = freezeQueryMapper;
    }

    @Override
    public List<WalletFreezeRowDTO> listHoldRelease(WalletFreezeQueryDTO query) {
        WalletShardContext.setUserId(query.getUserId());
        try {
            return freezeQueryMapper.listHoldRelease(query);
        } finally {
            WalletShardContext.clear();
        }
    }

    @Override
    public long countHoldRelease(WalletFreezeQueryDTO query) {
        WalletShardContext.setUserId(query.getUserId());
        try {
            return freezeQueryMapper.countHoldRelease(query);
        } finally {
            WalletShardContext.clear();
        }
    }
}
