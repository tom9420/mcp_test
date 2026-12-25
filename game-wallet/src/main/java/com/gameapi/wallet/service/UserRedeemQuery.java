package com.gameapi.wallet.service;

import com.gameapi.common.enums.WalletCurrency;
import com.gameapi.wallet.constant.WalletQueryLimits;
import com.gameapi.wallet.enums.UserTransactionType;
import com.gameapi.wallet.enums.WalletBizType;
import com.gameapi.wallet.enums.WalletLedgerDirection;
import com.gameapi.wallet.model.dto.UserTxItemDTO;
import com.gameapi.wallet.model.dto.UserTxQueryCommand;
import com.gameapi.wallet.model.dto.WalletLedgerQuery;
import com.gameapi.wallet.model.dto.WalletLedgerRow;
import com.gameapi.wallet.service.WalletQueryWindow.Window;
import java.util.ArrayList;
import java.util.List;

/** 读取个人中心 Redeem 冻结与释放记录。 */
final class UserRedeemQuery {

    private final WalletQueryStore queryStore;

    UserRedeemQuery(WalletQueryStore queryStore) {
        this.queryStore = queryStore;
    }

    /**
     * 读取时间窗内 Redeem 记录。
     *
     * @param command 查询命令
     * @param window 时间窗
     * @return Redeem 记录
     */
    List<UserTxItemDTO> load(UserTxQueryCommand command, Window window) {
        if (WalletQueryLimits.nonSuccessStatus(command.getStatus())) {
            return List.of();
        }
        List<UserTxItemDTO> items = new ArrayList<>();
        items.addAll(loadType(command.getUserId(), window, WalletBizType.REDEEM_HOLD));
        items.addAll(loadType(command.getUserId(), window, WalletBizType.REDEEM_RELEASE));
        return items;
    }

    private List<UserTxItemDTO> loadType(long userId, Window window, WalletBizType bizType) {
        WalletLedgerQuery query = WalletLedgerQuery.builder()
                .userId(userId)
                .startAt(window.startLocal())
                .endAt(window.endLocal())
                .currency(WalletCurrency.SC.name())
                .bizType(bizType.name())
                .offset(0)
                .limit(WalletQueryLimits.GAME_ORDER_SCAN_MAX)
                .build();
        List<UserTxItemDTO> items = new ArrayList<>();
        for (WalletLedgerRow row : queryStore.listLedgers(query)) {
            items.add(toRedeemItem(row));
        }
        return items;
    }

    private static UserTxItemDTO toRedeemItem(WalletLedgerRow row) {
        long before = WalletQueryAmounts.balanceBefore(row.getDirection(), row.getAmount(), row.getAvailableAfter());
        String action = WalletBizType.REDEEM_HOLD.name().equals(row.getBizType())
                ? WalletLedgerDirection.HOLD.name()
                : WalletLedgerDirection.RELEASE.name();
        return UserTxItemDTO.builder()
                .type(UserTransactionType.REDEEM.name())
                .ledgerId(row.getLedgerId())
                .currency(row.getCurrency())
                .redeemAction(action)
                .amount(WalletQueryAmounts.format(row.getCurrency(), row.getAmount()))
                .balanceBefore(WalletQueryAmounts.format(row.getCurrency(), before))
                .balanceAfter(WalletQueryAmounts.format(row.getCurrency(), row.getAvailableAfter()))
                .status(WalletQueryLimits.STATUS_SUCCESS)
                .createdAt(WalletQueryAmounts.formatTime(row.getCreatedAt()))
                .bizId(row.getBizId())
                .build();
    }
}
