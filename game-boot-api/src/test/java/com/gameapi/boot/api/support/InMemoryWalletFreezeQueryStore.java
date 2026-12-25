package com.gameapi.boot.api.support;

import com.gameapi.wallet.enums.WalletFreezeViewStatus;
import com.gameapi.wallet.enums.WalletLedgerDirection;
import com.gameapi.wallet.model.dto.WalletFreezeQueryDTO;
import com.gameapi.wallet.model.dto.WalletFreezeRowDTO;
import com.gameapi.wallet.service.WalletFreezeQueryStore;
import com.gameapi.wallet.service.WalletFundsStore;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 测试用内存冻结明细存储。分页语义与 SQL LIMIT 一致。 */
public final class InMemoryWalletFreezeQueryStore implements WalletFreezeQueryStore {

    private static final long NO_REMAINING = 0L;

    private static final Comparator<WalletFreezeRowDTO> NEWEST_FIRST = Comparator.comparing(
                    WalletFreezeRowDTO::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(WalletFreezeRowDTO::getId, Comparator.reverseOrder());

    private final WalletFundsStore walletFundsStore;

    /**
     * 构造内存冻结查询存储。
     *
     * @param walletFundsStore 资金存储
     */
    public InMemoryWalletFreezeQueryStore(WalletFundsStore walletFundsStore) {
        this.walletFundsStore = walletFundsStore;
    }

    @Override
    public List<WalletFreezeRowDTO> listHoldRelease(WalletFreezeQueryDTO query) {
        List<WalletFreezeRowDTO> matched = matchedRows(query);
        int from = Math.min(query.getOffset(), matched.size());
        int to = Math.min(from + query.getLimit(), matched.size());
        return List.copyOf(matched.subList(from, to));
    }

    @Override
    public long countHoldRelease(WalletFreezeQueryDTO query) {
        return matchedRows(query).size();
    }

    private List<WalletFreezeRowDTO> matchedRows(WalletFreezeQueryDTO query) {
        if (!(walletFundsStore instanceof InMemoryWalletFundsStore memory)) {
            return List.of();
        }
        List<WalletFreezeRowDTO> window = memory.listHoldRelease(query);
        Map<Long, Long> released = releasedByHold(window);
        List<WalletFreezeRowDTO> matched = new ArrayList<>();
        for (WalletFreezeRowDTO row : window) {
            WalletFreezeRowDTO enriched = withReleased(row, released);
            if (matchesStatus(enriched, query.getStatus())) {
                matched.add(enriched);
            }
        }
        matched.sort(NEWEST_FIRST);
        return matched;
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

    private static WalletFreezeRowDTO withReleased(WalletFreezeRowDTO row, Map<Long, Long> released) {
        long releasedAmount = NO_REMAINING;
        if (row.directionIs(WalletLedgerDirection.HOLD.code())) {
            releasedAmount = released.getOrDefault(row.getId(), NO_REMAINING);
        }
        return WalletFreezeRowDTO.builder()
                .id(row.getId())
                .bizType(row.getBizType())
                .bizId(row.getBizId())
                .resultCode(row.getResultCode())
                .amount(row.getAmount())
                .direction(row.getDirection())
                .reason(row.getReason())
                .createdAt(row.getCreatedAt())
                .releasedAmount(releasedAmount)
                .build();
    }

    private static boolean matchesStatus(WalletFreezeRowDTO row, String status) {
        if (status == null || status.isBlank()) {
            return true;
        }
        boolean hold = row.directionIs(WalletLedgerDirection.HOLD.code());
        boolean locked = hold && row.getAmount() - row.getReleasedAmount() > NO_REMAINING;
        if (WalletFreezeViewStatus.LOCKED.name().equals(status)) {
            return locked;
        }
        return !locked;
    }
}
