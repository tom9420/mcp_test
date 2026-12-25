package com.gameapi.wallet.service;

import com.gameapi.wallet.constant.WalletQueryLimits;
import com.gameapi.wallet.enums.UserTransactionType;
import com.gameapi.wallet.enums.VendorTxAction;
import com.gameapi.wallet.enums.VendorTxStatus;
import com.gameapi.wallet.model.dto.UserTxItemDTO;
import com.gameapi.wallet.model.dto.VendorTxOrderRow;
import com.gameapi.wallet.model.dto.WalletLedgerBalanceRow;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 将同一局的注单聚合成个人中心 Game 记录。 */
public final class GameRoundAssembler {

    private GameRoundAssembler() {
        // 禁止实例化。
    }

    /**
     * 按局号聚合注单。
     *
     * @param orders 注单
     * @param balances 流水余额
     * @param gameNames 游戏名
     * @param statusFilter 状态过滤，空表示不过滤
     * @return Game 记录，按时间倒序
     */
    public static List<UserTxItemDTO> assemble(
            List<VendorTxOrderRow> orders,
            Map<Long, WalletLedgerBalanceRow> balances,
            Map<Long, String> gameNames,
            String statusFilter) {
        Map<String, List<VendorTxOrderRow>> grouped = groupByRound(orders);
        List<UserTxItemDTO> items = new ArrayList<>();
        for (List<VendorTxOrderRow> roundOrders : grouped.values()) {
            UserTxItemDTO item = toItem(roundOrders, balances, gameNames);
            if (item != null && matchesStatus(item.getStatus(), statusFilter)) {
                items.add(item);
            }
        }
        items.sort(Comparator.comparing(UserTxItemDTO::getCreatedAt).reversed());
        return items;
    }

    private static Map<String, List<VendorTxOrderRow>> groupByRound(List<VendorTxOrderRow> orders) {
        Map<String, List<VendorTxOrderRow>> grouped = new HashMap<>();
        for (VendorTxOrderRow order : orders) {
            if (skipOrder(order)) {
                continue;
            }
            String roundId = VendorTxOrderFields.roundIdOf(order);
            List<VendorTxOrderRow> bucket = grouped.get(roundId);
            if (bucket == null) {
                bucket = newRoundBucket();
                grouped.put(roundId, bucket);
            }
            bucket.add(order);
        }
        return grouped;
    }

    private static List<VendorTxOrderRow> newRoundBucket() {
        return new ArrayList<>();
    }

    private static boolean skipOrder(VendorTxOrderRow order) {
        String roundId = VendorTxOrderFields.roundIdOf(order);
        if (roundId == null || roundId.isBlank()) {
            return true;
        }
        Integer status = VendorTxOrderFields.statusOf(order);
        return status != null && status == VendorTxStatus.CANCEL_PLACEHOLDER.code();
    }

    private static UserTxItemDTO toItem(
            List<VendorTxOrderRow> roundOrders,
            Map<Long, WalletLedgerBalanceRow> balances,
            Map<Long, String> gameNames) {
        roundOrders.sort(
                Comparator.comparing(VendorTxOrderRow::getCreatedAt).thenComparing(VendorTxOrderRow::getTxOrderId));
        VendorTxOrderRow first = roundOrders.get(0);
        RoundTotals totals = totalsOf(roundOrders);
        if (!totals.visible) {
            return null;
        }
        LedgerSpan span = ledgerSpan(roundOrders, balances);
        Long gameId = VendorTxOrderFields.gameIdOf(first);
        String gameName = gameId == null ? null : gameNames.get(gameId);
        String currency = VendorTxOrderFields.currencyOf(first);
        return UserTxItemDTO.builder()
                .type(UserTransactionType.GAME.name())
                .roundId(VendorTxOrderFields.roundIdOf(first))
                .gameCategory(null)
                .gameName(gameName)
                .currency(currency)
                .betAmount(WalletQueryAmounts.format(currency, totals.betAmount))
                .winAmount(WalletQueryAmounts.format(currency, totals.winAmount))
                .balanceBefore(span.before)
                .balanceAfter(span.after)
                .status(totals.status)
                .createdAt(WalletQueryAmounts.formatTime(VendorTxOrderFields.createdAtOf(first)))
                .build();
    }

    private static RoundTotals totalsOf(List<VendorTxOrderRow> roundOrders) {
        RoundAccumulator acc = new RoundAccumulator();
        for (VendorTxOrderRow order : roundOrders) {
            acc.accept(order);
        }
        return new RoundTotals(acc.bet, acc.win, statusOf(acc));
    }

    private static String statusOf(RoundAccumulator acc) {
        if (acc.cancelled && acc.bet == 0L) {
            return WalletQueryLimits.STATUS_CANCELLED;
        }
        if (acc.successBetOrPayout) {
            return WalletQueryLimits.STATUS_SUCCESS;
        }
        if (acc.pending) {
            return WalletQueryLimits.STATUS_PENDING;
        }
        return null;
    }

    private static boolean matchesStatus(String status, String statusFilter) {
        if (status == null) {
            return false;
        }
        return statusFilter == null || statusFilter.isBlank() || statusFilter.equals(status);
    }

    private static LedgerSpan ledgerSpan(
            List<VendorTxOrderRow> roundOrders, Map<Long, WalletLedgerBalanceRow> balances) {
        SpanCursor cursor = new SpanCursor();
        for (VendorTxOrderRow order : roundOrders) {
            cursor.consider(order, balances);
        }
        return cursor.toSpan();
    }

    private static final class RoundAccumulator {
        private long bet;
        private long win;
        private boolean successBetOrPayout;
        private boolean pending;
        private boolean cancelled;

        private void accept(VendorTxOrderRow order) {
            Integer statusCode = VendorTxOrderFields.statusOf(order);
            int status = statusCode == null ? 0 : statusCode;
            if (status == VendorTxStatus.PROCESSING.code()) {
                pending = true;
            }
            if (status != VendorTxStatus.SUCCESS.code()) {
                return;
            }
            applySuccess(order);
        }

        private void applySuccess(VendorTxOrderRow order) {
            long amount = VendorTxOrderFields.amountOf(order);
            String action = VendorTxOrderFields.actionOf(order);
            if (VendorTxAction.BET.name().equals(action)) {
                bet += amount;
                successBetOrPayout = true;
                return;
            }
            if (VendorTxAction.PAYOUT.name().equals(action)) {
                win += amount;
                successBetOrPayout = true;
                return;
            }
            if (isCancelAction(action)) {
                bet = Math.max(0L, bet - amount);
                cancelled = true;
            }
        }

        private static boolean isCancelAction(String action) {
            return VendorTxAction.CANCEL.name().equals(action)
                    || VendorTxAction.ROLLBACK.name().equals(action);
        }
    }

    private static final class SpanCursor {
        private WalletLedgerBalanceRow first;
        private WalletLedgerBalanceRow last;
        private LocalDateTime firstAt;
        private LocalDateTime lastAt;

        private void consider(VendorTxOrderRow order, Map<Long, WalletLedgerBalanceRow> balances) {
            Long ledgerId = VendorTxOrderFields.ledgerIdOf(order);
            if (ledgerId == null) {
                return;
            }
            WalletLedgerBalanceRow row = balances.get(ledgerId);
            if (row == null) {
                return;
            }
            LocalDateTime createdAt = VendorTxOrderFields.createdAtOf(order);
            rememberFirst(row, createdAt);
            rememberLast(row, createdAt);
        }

        private void rememberFirst(WalletLedgerBalanceRow row, LocalDateTime createdAt) {
            if (first == null || createdAt.isBefore(firstAt)) {
                first = row;
                firstAt = createdAt;
            }
        }

        private void rememberLast(WalletLedgerBalanceRow row, LocalDateTime createdAt) {
            if (last == null || !createdAt.isBefore(lastAt)) {
                last = row;
                lastAt = createdAt;
            }
        }

        private LedgerSpan toSpan() {
            if (first == null || last == null) {
                return new LedgerSpan(null, null);
            }
            long beforeMinor = WalletQueryAmounts.balanceBefore(
                    first.getDirection(), first.getAmount(), first.getAvailableAfter());
            return new LedgerSpan(
                    WalletQueryAmounts.format(first.getCurrency(), beforeMinor),
                    WalletQueryAmounts.format(last.getCurrency(), last.getAvailableAfter()));
        }
    }

    private static final class RoundTotals {
        private final long betAmount;
        private final long winAmount;
        private final String status;
        private final boolean visible;

        private RoundTotals(long betAmount, long winAmount, String status) {
            this.betAmount = betAmount;
            this.winAmount = winAmount;
            this.status = status;
            this.visible = status != null;
        }
    }

    private static final class LedgerSpan {
        private final String before;
        private final String after;

        private LedgerSpan(String before, String after) {
            this.before = before;
            this.after = after;
        }
    }
}
