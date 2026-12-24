package com.gameapi.wallet.service;

import com.gameapi.wallet.model.dto.WalletFreezeQueryDTO;
import com.gameapi.wallet.model.dto.WalletFreezeRowDTO;
import java.util.List;

/** 按用户读取冻结与解冻记录。 */
public interface WalletFreezeQueryStore {

    /**
     * 读取该用户所在分片时间窗内的成功 hold/release。
     *
     * @param query 查询条件
     * @return 记录
     */
    List<WalletFreezeRowDTO> listHoldRelease(WalletFreezeQueryDTO query);
}
