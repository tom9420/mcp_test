package com.gameapi.wallet.service;

import com.gameapi.wallet.enums.WalletFreezeViewStatus;
import com.gameapi.wallet.enums.WalletLedgerDirection;
import com.gameapi.wallet.model.dto.WalletFreezeItemDTO;
import com.gameapi.wallet.model.dto.WalletFreezeRowDTO;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 把冻结流水组装成后台明细。 */
final class WalletFreezeViews {

    private static final long NO_REMAINING = 0L;

    private WalletFreezeViews() {
        // 禁止实例化。
    }

    static List<WalletFreezeItemDTO> toItems(List<WalletFreezeRowDTO> rows, String statusFilter) {
        Map<Long, Long> released = releasedByHold(rows);
        WalletFreezeViewStatus filter = parseFilter(statusFilter);
        List<WalletFreezeItemDTO> items = new ArrayList<>(rows.size());
        for (WalletFreezeRowDTO row : rows) {
            WalletFreezeItemDTO item = toItem(row, released);
            if (filter == null || filter.name().equals(item.getStatus())) {
                items.add(item);
            }
        }
        return items;
    }

    private static WalletFreezeItemDTO toItem(WalletFreezeRowDTO row, Map<Long, Long> released) {
        boolean hold = row.directionIs(WalletLedgerDirection.HOLD.code());
        long holdId = hold ? row.getId() : row.holdIdOrSelf();
        String viewStatus = WalletFreezeViewStatus.RELEASED.name();
        if (hold) {
            long remain = row.getAmount() - released.getOrDefault(holdId, NO_REMAINING);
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

    private static Map<Long, Long> releasedByHold(List<WalletFreezeRowDTO> rows) {
        Map<Long, Long> released = new HashMap<>();
        for (WalletFreezeRowDTO row : rows) {
            if (!row.directionIs(WalletLedgerDirection.RELEASE.code())) {
                continue;
            }
            long holdId = row.holdIdOrSelf();
            released.put(holdId, released.getOrDefault(holdId, 0L) + row.getAmount());
        }
        return released;
    }

    private static WalletFreezeViewStatus parseFilter(String statusFilter) {
        if (statusFilter == null || statusFilter.isBlank()) {
            return null;
        }
        WalletFreezeViewStatus status = WalletFreezeViewStatus.fromRaw(statusFilter);
        if (status == null) {
            throw WalletFreezeQueryService.bad("status is invalid");
        }
        return status;
    }
}
