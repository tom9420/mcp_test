package com.gameapi.boot.api.support;

import com.gameapi.common.enums.ApiMessages;
import com.gameapi.wallet.model.dto.VendorTxOrderRow;
import com.gameapi.wallet.model.dto.WalletGameOrderQuery;
import com.gameapi.wallet.model.dto.WalletLedgerBalanceRow;
import com.gameapi.wallet.model.dto.WalletLedgerQuery;
import com.gameapi.wallet.model.dto.WalletLedgerRow;
import com.gameapi.wallet.service.WalletQueryStore;
import com.gameapi.wallet.service.WalletStore;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** 测试用内存查询存储。 */
public final class InMemoryWalletQueryStore implements WalletQueryStore {

    private final WalletStore walletStore;
    private final Map<Long, List<WalletLedgerRow>> ledgers = new ConcurrentHashMap<>();
    private final Map<Long, List<VendorTxOrderRow>> orders = new ConcurrentHashMap<>();

    /**
     * 构造内存查询存储。
     *
     * @param walletStore 钱包存储
     */
    public InMemoryWalletQueryStore(WalletStore walletStore) {
        this.walletStore = walletStore;
    }

    /**
     * 记录一条成功流水。
     *
     * @param row 流水
     */
    public void addLedger(WalletLedgerRow row) {
        ledgers.computeIfAbsent(row.getUserId(), key -> new CopyOnWriteArrayList<>())
                .add(row);
    }

    /**
     * 记录一条游戏注单。
     *
     * @param row 注单
     */
    public void addVendorOrder(VendorTxOrderRow row) {
        orders.computeIfAbsent(row.getUserId(), key -> new CopyOnWriteArrayList<>())
                .add(row);
    }

    /**
     * 确认钱包账户存在。
     *
     * @param userId 用户 ID
     */
    @Override
    public void requireAccount(long userId) {
        try {
            walletStore.load(userId);
        } catch (IllegalStateException ex) {
            throw new IllegalStateException(ApiMessages.WALLET_ACCOUNT_NOT_FOUND.text(), ex);
        }
    }

    /**
     * 分页读取流水。
     *
     * @param query 查询条件
     * @return 流水
     */
    @Override
    public List<WalletLedgerRow> listLedgers(WalletLedgerQuery query) {
        List<WalletLedgerRow> matched = matchedLedgers(query);
        int from = Math.min(query.getOffset(), matched.size());
        int to = Math.min(from + query.getLimit(), matched.size());
        return matched.subList(from, to);
    }

    /**
     * 统计流水条数。
     *
     * @param query 查询条件
     * @return 条数
     */
    @Override
    public long countLedgers(WalletLedgerQuery query) {
        return matchedLedgers(query).size();
    }

    /**
     * 读取时间窗内游戏注单。
     *
     * @param query 查询条件
     * @return 注单
     */
    @Override
    public List<VendorTxOrderRow> listVendorOrders(WalletGameOrderQuery query) {
        List<VendorTxOrderRow> matched = new ArrayList<>();
        for (VendorTxOrderRow row : orders.getOrDefault(query.getUserId(), List.of())) {
            if (inWindow(row, query) && matchGame(row, query)) {
                matched.add(row);
            }
        }
        matched.sort(Comparator.comparing(VendorTxOrderRow::getCreatedAt).reversed());
        if (matched.size() > query.getLimit()) {
            return matched.subList(0, query.getLimit());
        }
        return matched;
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
        List<WalletLedgerBalanceRow> rows = new ArrayList<>();
        for (WalletLedgerRow ledger : ledgers.getOrDefault(userId, List.of())) {
            if (ledgerIds.contains(ledger.getLedgerId())) {
                rows.add(toBalance(ledger));
            }
        }
        return rows;
    }

    private List<WalletLedgerRow> matchedLedgers(WalletLedgerQuery query) {
        List<WalletLedgerRow> matched = new ArrayList<>();
        for (WalletLedgerRow row : ledgers.getOrDefault(query.getUserId(), List.of())) {
            if (matchLedger(row, query)) {
                matched.add(row);
            }
        }
        matched.sort(Comparator.comparing(WalletLedgerRow::getCreatedAt)
                .thenComparing(WalletLedgerRow::getLedgerId)
                .reversed());
        return matched;
    }

    private static boolean matchLedger(WalletLedgerRow row, WalletLedgerQuery query) {
        if (outsideWindow(row.getCreatedAt(), query.getStartAt(), query.getEndAt())) {
            return false;
        }
        if (query.getCurrency() != null && !query.getCurrency().equals(row.getCurrency())) {
            return false;
        }
        return query.getBizType() == null || query.getBizType().equals(row.getBizType());
    }

    private static boolean inWindow(VendorTxOrderRow row, WalletGameOrderQuery query) {
        return !outsideWindow(row.getCreatedAt(), query.getStartAt(), query.getEndAt());
    }

    private static boolean outsideWindow(LocalDateTime createdAt, LocalDateTime startAt, LocalDateTime endAt) {
        return createdAt.isBefore(startAt) || !createdAt.isBefore(endAt);
    }

    private static boolean matchGame(VendorTxOrderRow row, WalletGameOrderQuery query) {
        return query.getGameIds() == null || query.getGameIds().contains(row.getGameId());
    }

    private static WalletLedgerBalanceRow toBalance(WalletLedgerRow ledger) {
        WalletLedgerBalanceRow row = new WalletLedgerBalanceRow();
        row.setLedgerId(ledger.getLedgerId());
        row.setCurrency(ledger.getCurrency());
        row.setDirection(ledger.getDirection());
        row.setAmount(ledger.getAmount());
        row.setAvailableAfter(ledger.getAvailableAfter());
        return row;
    }
}
