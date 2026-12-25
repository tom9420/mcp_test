package com.gameapi.wallet.service;

import com.gameapi.common.enums.WalletCurrency;
import com.gameapi.wallet.constant.WalletQueryLimits;
import com.gameapi.wallet.enums.WalletBizType;
import com.gameapi.wallet.enums.WalletLedgerDirection;
import com.gameapi.wallet.model.dto.TxPageDTO;
import com.gameapi.wallet.model.dto.WalletLedgerQuery;
import com.gameapi.wallet.model.dto.WalletLedgerRow;
import com.gameapi.wallet.model.dto.WalletTxItemDTO;
import com.gameapi.wallet.model.dto.WalletTxQueryCommand;
import com.gameapi.wallet.service.WalletQueryWindow.Window;
import java.util.ArrayList;
import java.util.List;

/** 查询当前用户资金历史。 */
final class WalletHistoryQueryService {

    private final WalletQueryStore queryStore;

    WalletHistoryQueryService(WalletQueryStore queryStore) {
        this.queryStore = queryStore;
    }

    /**
     * 查询当前用户资金历史。
     *
     * @param command 查询命令
     * @return 分页流水
     */
    TxPageDTO<WalletTxItemDTO> walletTransactions(WalletTxQueryCommand command) {
        WalletQueryAccount.require(queryStore, command.getUserId());
        int page = WalletQueryWindow.pageOf(command.getPage());
        int pageSize = WalletQueryWindow.pageSizeOf(command.getPageSize());
        if (WalletQueryLimits.nonSuccessStatus(command.getStatus())) {
            return WalletQueryPages.emptyPage(page, pageSize);
        }
        Window window = WalletQueryWindow.resolveWallet(command.getDate(), command.getStart(), command.getEnd());
        WalletLedgerQuery query = ledgerQuery(command, window, page, pageSize);
        long total = queryStore.countLedgers(query);
        List<WalletTxItemDTO> list = new ArrayList<>();
        for (WalletLedgerRow row : queryStore.listLedgers(query)) {
            list.add(toWalletItem(row));
        }
        return WalletQueryPages.pageOf(list, total, page, pageSize);
    }

    private WalletLedgerQuery ledgerQuery(WalletTxQueryCommand command, Window window, int page, int pageSize) {
        String currency = WalletQueryLimits.blankToNull(command.getCurrency());
        String bizType = WalletQueryLimits.blankToNull(command.getType());
        if (currency != null && !WalletCurrency.isSupported(currency)) {
            throw WalletQueryWindow.badRequest();
        }
        if (bizType != null && !supportedBizType(bizType)) {
            throw WalletQueryWindow.badRequest();
        }
        return WalletLedgerQuery.builder()
                .userId(command.getUserId())
                .startAt(window.startLocal())
                .endAt(window.endLocal())
                .currency(currency)
                .bizType(bizType)
                .offset(WalletQueryWindow.offsetOf(page, pageSize))
                .limit(pageSize)
                .build();
    }

    private static WalletTxItemDTO toWalletItem(WalletLedgerRow row) {
        long before = WalletQueryAmounts.balanceBefore(row.getDirection(), row.getAmount(), row.getAvailableAfter());
        return WalletTxItemDTO.builder()
                .ledgerId(row.getLedgerId())
                .currency(row.getCurrency())
                .type(row.getBizType())
                .direction(directionName(row.getDirection()))
                .amount(WalletQueryAmounts.format(row.getCurrency(), row.getAmount()))
                .balanceBefore(WalletQueryAmounts.format(row.getCurrency(), before))
                .balanceAfter(WalletQueryAmounts.format(row.getCurrency(), row.getAvailableAfter()))
                .status(WalletQueryLimits.STATUS_SUCCESS)
                .createdAt(WalletQueryAmounts.formatTime(row.getCreatedAt()))
                .bizId(row.getBizId())
                .build();
    }

    private static boolean supportedBizType(String bizType) {
        for (WalletBizType value : WalletBizType.values()) {
            if (value.name().equals(bizType)) {
                return true;
            }
        }
        return false;
    }

    private static String directionName(int direction) {
        for (WalletLedgerDirection value : WalletLedgerDirection.values()) {
            if (value.code() == direction) {
                return value.name();
            }
        }
        throw WalletQueryWindow.badRequest();
    }
}
