package com.gameapi.boot.api.support;

import com.gameapi.common.enums.WalletCurrency;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.wallet.enums.WalletBizType;
import com.gameapi.wallet.model.dto.WalletFreezeQueryDTO;
import com.gameapi.wallet.model.dto.WalletFreezeRowDTO;
import com.gameapi.wallet.model.dto.WalletFundsCommand;
import com.gameapi.wallet.model.dto.WalletFundsResult;
import com.gameapi.wallet.model.dto.WalletLedgerRow;
import com.gameapi.wallet.model.dto.WalletSnapshot;
import com.gameapi.wallet.service.WalletFundsErrors;
import com.gameapi.wallet.service.WalletFundsStore;
import com.gameapi.wallet.service.WalletStore;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/** 测试用内存资金存储。 */
public final class InMemoryWalletFundsStore implements WalletFundsStore {

    private final WalletStore walletStore;
    private final InMemoryWalletStore memoryWalletStore;
    private final Map<String, MemoryIdem> idempotents = new ConcurrentHashMap<>();
    private final Map<String, MemoryIdem> bizKeys = new ConcurrentHashMap<>();
    private final Map<Long, MemoryHold> holds = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong(1L);
    private final Map<Long, List<WalletFreezeRowDTO>> freezeRows = new ConcurrentHashMap<>();
    private InMemoryWalletQueryStore queryStore;

    /**
     * 构造内存资金存储。
     *
     * @param walletStore 钱包存储
     */
    public InMemoryWalletFundsStore(WalletStore walletStore) {
        this.walletStore = walletStore;
        this.memoryWalletStore = walletStore instanceof InMemoryWalletStore memory ? memory : null;
    }

    /**
     * 绑定只读查询存储，成功非零流水会写入其中。
     *
     * @param queryStore 查询存储
     */
    public void setQueryStore(InMemoryWalletQueryStore queryStore) {
        this.queryStore = queryStore;
    }

    /**
     * 执行一笔资金动作。
     *
     * @param command 规范化命令
     * @return 成功结果
     */
    @Override
    public WalletFundsResult apply(WalletFundsCommand command) {
        MemoryIdem existing = idempotents.get(keyOf(command.getUserId(), command.getIdemKey()));
        if (existing != null) {
            return replay(existing, command);
        }
        WalletSnapshot snapshot = loadAccount(command.getUserId());
        assertRelease(command);
        rejectDuplicateBiz(command);
        WalletSnapshot after = mutate(snapshot, command);
        if (memoryWalletStore != null) {
            memoryWalletStore.replace(after);
        }
        return recordSuccess(command, after);
    }

    private WalletFundsResult replay(MemoryIdem existing, WalletFundsCommand command) {
        if (!sameRequest(existing, command)) {
            throw WalletFundsErrors.conflict();
        }
        loadAccount(command.getUserId());
        return WalletFundsResult.builder()
                .ledgerId(existing.ledgerId)
                .availableAfter(existing.availableAfter)
                .lockedScAfter(existing.lockedScAfter)
                .holdId(existing.holdId)
                .build();
    }

    private static boolean sameRequest(MemoryIdem existing, WalletFundsCommand command) {
        return existing.userId == command.getUserId()
                && existing.amount == command.getAmountMinor()
                && existing.currency.equals(command.getCurrency().name())
                && existing.direction == command.directionCode()
                && existing.bizType.equals(command.bizTypeName())
                && sameHold(existing, command);
    }

    private static boolean sameHold(MemoryIdem existing, WalletFundsCommand command) {
        if (command.releaseAction()) {
            return Objects.equals(existing.holdId, command.getHoldId());
        }
        return command.getHoldId() == null && Objects.equals(existing.bizId, command.getBizId());
    }

    private void rejectDuplicateBiz(WalletFundsCommand command) {
        if (command.releaseAction()) {
            return;
        }
        MemoryIdem occupied = bizKeys.get(bizKeyOf(command));
        if (occupied != null) {
            throw WalletFundsErrors.conflict();
        }
    }

    private WalletSnapshot loadAccount(long userId) {
        try {
            return walletStore.load(userId);
        } catch (IllegalStateException ex) {
            throw WalletFundsErrors.notFoundAccount();
        }
    }

    private void assertRelease(WalletFundsCommand command) {
        if (!command.releaseAction()) {
            return;
        }
        MemoryHold hold = holds.get(command.getHoldId());
        if (hold == null
                || hold.userId != command.getUserId()
                || !command.expectedHoldType().name().equals(hold.bizType)) {
            throw WalletFundsErrors.holdMissing();
        }
        if (command.getAmountMinor() > hold.remain) {
            throw WalletFundsErrors.releaseExceeds();
        }
    }

    private WalletSnapshot mutate(WalletSnapshot snapshot, WalletFundsCommand command) {
        if (command.getAmountMinor() == 0L) {
            return snapshot;
        }
        long amount = command.getAmountMinor();
        return switch (command.getDirection()) {
            case CREDIT -> credit(snapshot, command.getCurrency(), amount);
            case DEBIT -> debit(snapshot, command.getCurrency(), amount);
            case HOLD -> hold(snapshot, amount);
            case RELEASE -> release(snapshot, amount);
            case ZERO -> snapshot;
        };
    }

    private WalletSnapshot credit(WalletSnapshot snapshot, WalletCurrency currency, long amount) {
        if (currency == WalletCurrency.GC) {
            return copy(
                    snapshot, snapshot.getGcAvailable() + amount, snapshot.getScAvailable(), snapshot.getLockedSc());
        }
        return copy(snapshot, snapshot.getGcAvailable(), snapshot.getScAvailable() + amount, snapshot.getLockedSc());
    }

    private WalletSnapshot debit(WalletSnapshot snapshot, WalletCurrency currency, long amount) {
        long available = availableOf(snapshot, currency);
        if (available < amount) {
            throw WalletFundsErrors.insufficient();
        }
        if (currency == WalletCurrency.GC) {
            return copy(snapshot, available - amount, snapshot.getScAvailable(), snapshot.getLockedSc());
        }
        return copy(snapshot, snapshot.getGcAvailable(), available - amount, snapshot.getLockedSc());
    }

    private WalletSnapshot hold(WalletSnapshot snapshot, long amount) {
        if (snapshot.getScAvailable() < amount) {
            throw WalletFundsErrors.insufficient();
        }
        return copy(
                snapshot,
                snapshot.getGcAvailable(),
                snapshot.getScAvailable() - amount,
                snapshot.getLockedSc() + amount);
    }

    private WalletSnapshot release(WalletSnapshot snapshot, long amount) {
        if (snapshot.getLockedSc() < amount) {
            throw WalletFundsErrors.releaseExceeds();
        }
        return copy(
                snapshot,
                snapshot.getGcAvailable(),
                snapshot.getScAvailable() + amount,
                snapshot.getLockedSc() - amount);
    }

    private WalletFundsResult recordSuccess(WalletFundsCommand command, WalletSnapshot after) {
        Long ledgerId = command.getAmountMinor() == 0L ? null : ids.getAndIncrement();
        Long holdId = command.getHoldId();
        if (command.holdAction()) {
            holdId = ids.getAndIncrement();
            holds.put(holdId, new MemoryHold(command.getUserId(), command.getAmountMinor(), command.bizTypeName()));
        }
        if (command.releaseAction() && command.getAmountMinor() > 0L) {
            holds.get(command.getHoldId()).remain -= command.getAmountMinor();
        }
        MemoryIdem row = new MemoryIdem(
                command.getUserId(),
                command.getIdemKey(),
                command.getCurrency().name(),
                command.getAmountMinor(),
                command.directionCode(),
                command.bizTypeName(),
                command.getBizId(),
                ledgerId,
                holdId,
                availableOf(after, command.getCurrency()),
                after.getLockedSc());
        idempotents.put(keyOf(command.getUserId(), command.getIdemKey()), row);
        if (!command.releaseAction()) {
            bizKeys.put(bizKeyOf(command), row);
        }
        recordFreeze(command, holdId);
        recordLedger(command, ledgerId, availableOf(after, command.getCurrency()));
        return WalletFundsResult.builder()
                .ledgerId(ledgerId)
                .availableAfter(availableOf(after, command.getCurrency()))
                .lockedScAfter(after.getLockedSc())
                .holdId(holdId)
                .build();
    }

    /**
     * 读取时间窗内的冻结与解冻记录。
     *
     * @param query 查询条件
     * @return 记录
     */
    public List<WalletFreezeRowDTO> listHoldRelease(WalletFreezeQueryDTO query) {
        List<WalletFreezeRowDTO> rows = freezeRows.getOrDefault(query.getUserId(), List.of());
        List<WalletFreezeRowDTO> filtered = new ArrayList<>();
        for (WalletFreezeRowDTO row : rows) {
            if (inWindow(row, query)) {
                filtered.add(row);
            }
        }
        return List.copyOf(filtered);
    }

    private void recordFreeze(WalletFundsCommand command, Long holdId) {
        if (!freezeBizType(command.getBizType())) {
            return;
        }
        long id = holdId == null ? ids.getAndIncrement() : holdId;
        if (command.getBizType() == WalletBizType.REDEEM_RELEASE
                || command.getBizType() == WalletBizType.ADMIN_RELEASE) {
            id = ids.getAndIncrement();
        }
        freezeRows
                .computeIfAbsent(command.getUserId(), key -> new CopyOnWriteArrayList<>())
                .add(WalletFreezeRowDTO.builder()
                        .id(id)
                        .bizType(command.bizTypeName())
                        .bizId(command.getBizId())
                        .resultCode(command.getHoldId() == null ? null : Long.toString(command.getHoldId()))
                        .amount(command.getAmountMinor())
                        .direction(command.directionCode())
                        .reason(command.getReason())
                        .createdAt(LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC))
                        .build());
    }

    private static boolean freezeBizType(WalletBizType bizType) {
        return bizType == WalletBizType.REDEEM_HOLD
                || bizType == WalletBizType.REDEEM_RELEASE
                || bizType == WalletBizType.ADMIN_HOLD
                || bizType == WalletBizType.ADMIN_RELEASE;
    }

    private static boolean inWindow(WalletFreezeRowDTO row, WalletFreezeQueryDTO query) {
        return row.getCreatedAt() != null
                && !row.getCreatedAt().isBefore(query.getStartAt())
                && row.getCreatedAt().isBefore(query.getEndAt());
    }

    private void recordLedger(WalletFundsCommand command, Long ledgerId, long availableAfter) {
        if (queryStore == null || ledgerId == null) {
            return;
        }
        WalletLedgerRow ledger = new WalletLedgerRow();
        ledger.setLedgerId(ledgerId);
        ledger.setUserId(command.getUserId());
        ledger.setCurrency(command.getCurrency().name());
        ledger.setBizType(command.bizTypeName());
        ledger.setBizId(command.getBizId());
        ledger.setDirection(command.directionCode());
        ledger.setAmount(command.getAmountMinor());
        ledger.setAvailableAfter(availableAfter);
        ledger.setCreatedAt(LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC));
        queryStore.addLedger(ledger);
    }

    private static WalletSnapshot copy(WalletSnapshot snapshot, long gc, long sc, long locked) {
        return new WalletSnapshot(snapshot.getUserId(), gc, sc, locked, snapshot.getCurrentCurrency());
    }

    private static long availableOf(WalletSnapshot snapshot, WalletCurrency currency) {
        return currency == WalletCurrency.GC ? snapshot.getGcAvailable() : snapshot.getScAvailable();
    }

    private static String keyOf(long userId, String idemKey) {
        return userId + ":" + idemKey;
    }

    private static String bizKeyOf(WalletFundsCommand command) {
        return command.bizTypeName() + ":" + command.getBizId();
    }

    private static final class MemoryIdem {
        private final long userId;
        private final String idemKey;
        private final String currency;
        private final long amount;
        private final int direction;
        private final String bizType;
        private final String bizId;
        private final Long ledgerId;
        private final Long holdId;
        private final long availableAfter;
        private final long lockedScAfter;

        private MemoryIdem(
                long userId,
                String idemKey,
                String currency,
                long amount,
                int direction,
                String bizType,
                String bizId,
                Long ledgerId,
                Long holdId,
                long availableAfter,
                long lockedScAfter) {
            this.userId = userId;
            this.idemKey = idemKey;
            this.currency = currency;
            this.amount = amount;
            this.direction = direction;
            this.bizType = bizType;
            this.bizId = bizId;
            this.ledgerId = ledgerId;
            this.holdId = holdId;
            this.availableAfter = availableAfter;
            this.lockedScAfter = lockedScAfter;
        }
    }

    private static final class MemoryHold {
        private final long userId;
        private final String bizType;
        private long remain;

        private MemoryHold(long userId, long remain, String bizType) {
            this.userId = userId;
            this.remain = remain;
            this.bizType = bizType;
        }
    }
}
