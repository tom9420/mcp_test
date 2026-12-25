package com.gameapi.wallet.service;

import com.gameapi.wallet.enums.WalletFreezeViewStatus;
import com.gameapi.wallet.enums.WalletLedgerDirection;
import com.gameapi.wallet.model.dto.WalletFreezeItemDTO;
import com.gameapi.wallet.model.dto.WalletFreezeRowDTO;
import java.util.ArrayList;
import java.util.List;

/** 把冻结流水组装成后台明细。 */
final class WalletFreezeViews {

    private static final long NO_REMAINING = 0L;

    private WalletFreezeViews() {
        // 禁止实例化。
    }

    static List<WalletFreezeItemDTO> toItems(List<WalletFreezeRowDTO> rows) {
        List<WalletFreezeItemDTO> items = new ArrayList<>(rows.size());
        for (WalletFreezeRowDTO row : rows) {
            items.add(toItem(row));
        }
        return List.copyOf(items);
    }

    static String requireStatus(String statusFilter) {
        if (statusFilter == null || statusFilter.isBlank()) {
            return null;
        }
        WalletFreezeViewStatus status = WalletFreezeViewStatus.fromRaw(statusFilter);
        if (status == null) {
            throw WalletFreezeQueryService.bad("status is invalid");
        }
        return status.name();
    }

    private static WalletFreezeItemDTO toItem(WalletFreezeRowDTO row) {
        boolean hold = row.directionIs(WalletLedgerDirection.HOLD.code());
        long holdId = hold ? row.getId() : row.holdIdOrSelf();
        String viewStatus = WalletFreezeViewStatus.RELEASED.name();
        if (hold) {
            long remain = row.getAmount() - row.getReleasedAmount();
            if (remain > NO_REMAINING) {
                viewStatus = WalletFreezeViewStatus.LOCKED.name();
            }
        }
        return WalletFreezeItemDTO.builder()
                .holdId(holdId)
                .bizType(row.getBizType())
                .amount(WalletAmountFormat.sc(row.getAmount()))
                .status(viewStatus)
                .reason(hold ? null : row.getReason())
                .createdAt(row.createdAtUtc())
                .build();
    }
}
