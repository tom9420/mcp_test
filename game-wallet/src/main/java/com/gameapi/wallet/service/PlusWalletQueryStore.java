package com.gameapi.wallet.service;

import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.enums.WalletCurrency;
import com.gameapi.shard.context.WalletShardContext;
import com.gameapi.wallet.mapper.WalletSummaryMapper;
import com.gameapi.wallet.model.dto.GameSettleOrderRow;
import com.gameapi.wallet.model.dto.VendorTxOrderRow;
import com.gameapi.wallet.model.dto.WalletGameOrderQuery;
import com.gameapi.wallet.model.dto.WalletLedgerBalanceRow;
import com.gameapi.wallet.model.dto.WalletLedgerQuery;
import com.gameapi.wallet.model.dto.WalletLedgerRow;
import com.gameapi.wallet.model.dto.WalletSummaryRow;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** 通过 MyBatis 只读查询流水分页与游戏注单。 */
public final class PlusWalletQueryStore implements WalletQueryStore {

    private final WalletSummaryMapper summaryMapper;

    /**
     * 构造只读查询存储。
     *
     * @param summaryMapper 摘要与流水 Mapper
     */
    public PlusWalletQueryStore(WalletSummaryMapper summaryMapper) {
        this.summaryMapper = summaryMapper;
    }

    /**
     * 确认钱包账户存在。
     *
     * @param userId 用户 ID
     */
    @Override
    public void requireAccount(long userId) {
        inWalletContext(userId, () -> {
            WalletSummaryRow row =
                    summaryMapper.loadSummary(userId, WalletCurrency.GC.name(), WalletCurrency.SC.name());
            if (row == null || row.getGcAvailable() == null) {
                throw new IllegalStateException(ApiMessages.WALLET_ACCOUNT_NOT_FOUND.text());
            }
            return Boolean.TRUE;
        });
    }

    /**
     * 分页读取流水。
     *
     * @param query 查询条件
     * @return 流水
     */
    @Override
    public List<WalletLedgerRow> listLedgers(WalletLedgerQuery query) {
        return inWalletContext(query.getUserId(), () -> summaryMapper.listLedgers(query));
    }

    /**
     * 统计流水条数。
     *
     * @param query 查询条件
     * @return 条数
     */
    @Override
    public long countLedgers(WalletLedgerQuery query) {
        return inWalletContext(query.getUserId(), () -> summaryMapper.countLedgers(query));
    }

    /**
     * 读取时间窗内游戏注单。
     *
     * @param query 查询条件
     * @return 注单
     */
    @Override
    public List<VendorTxOrderRow> listVendorOrders(WalletGameOrderQuery query) {
        return inWalletContext(query.getUserId(), () -> mergeSettleLedgers(query));
    }

    /**
     * 按流水 ID 批量读取可用余额。
     *
     * @param userId 用户 ID
     * @param ledgerIds 流水 ID
     * @return 余额投影
     */
    @Override
    public List<WalletLedgerBalanceRow> listLedgerBalances(long userId, List<Long> ledgerIds) {
        if (ledgerIds == null || ledgerIds.isEmpty()) {
            return List.of();
        }
        return inWalletContext(userId, () -> summaryMapper.listLedgerBalances(userId, ledgerIds));
    }

    private List<VendorTxOrderRow> mergeSettleLedgers(WalletGameOrderQuery query) {
        List<VendorTxOrderRow> orders = summaryMapper.listVendorOrders(query);
        Map<Long, Long> ledgerByTx = new HashMap<>();
        for (GameSettleOrderRow settle : summaryMapper.listSettleOrders(query)) {
            if (settle.getTxOrderId() != null && settle.getWalletLedgerId() != null) {
                ledgerByTx.put(settle.getTxOrderId(), settle.getWalletLedgerId());
            }
        }
        for (VendorTxOrderRow order : orders) {
            if (order.getWalletLedgerId() == null && order.getTxOrderId() != null) {
                order.setWalletLedgerId(ledgerByTx.get(order.getTxOrderId()));
            }
        }
        return orders;
    }

    private <T> T inWalletContext(long userId, Supplier<T> work) {
        WalletShardContext.setUserId(userId);
        try {
            return work.get();
        } finally {
            WalletShardContext.clear();
        }
    }
}
