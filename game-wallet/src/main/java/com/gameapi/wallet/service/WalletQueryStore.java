package com.gameapi.wallet.service;

import com.gameapi.wallet.model.dto.VendorTxOrderRow;
import com.gameapi.wallet.model.dto.WalletGameOrderQuery;
import com.gameapi.wallet.model.dto.WalletLedgerBalanceRow;
import com.gameapi.wallet.model.dto.WalletLedgerQuery;
import com.gameapi.wallet.model.dto.WalletLedgerRow;
import java.util.List;

/** 资金历史与游戏注单只读存储。 */
public interface WalletQueryStore {

    /**
     * 确认钱包账户存在。不存在时抛出与摘要相同的失败。
     *
     * @param userId 用户 ID
     */
    void requireAccount(long userId);

    /**
     * 分页读取流水。
     *
     * @param query 查询条件
     * @return 流水
     */
    List<WalletLedgerRow> listLedgers(WalletLedgerQuery query);

    /**
     * 统计流水条数。
     *
     * @param query 查询条件
     * @return 条数
     */
    long countLedgers(WalletLedgerQuery query);

    /**
     * 读取时间窗内游戏注单。
     *
     * @param query 查询条件
     * @return 注单
     */
    List<VendorTxOrderRow> listVendorOrders(WalletGameOrderQuery query);

    /**
     * 按流水 ID 批量读取可用余额。
     *
     * @param userId 用户 ID
     * @param ledgerIds 流水 ID
     * @return 余额投影
     */
    List<WalletLedgerBalanceRow> listLedgerBalances(long userId, List<Long> ledgerIds);
}
