package com.gameapi.wallet.service;

import com.gameapi.common.enums.AccountStatus;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.shard.context.WalletShardContext;
import com.gameapi.wallet.constant.WalletFundsLimits;
import com.gameapi.wallet.enums.WalletIdempotentStatus;
import com.gameapi.wallet.enums.WalletLedgerDirection;
import com.gameapi.wallet.mapper.WalletAccountMapper;
import com.gameapi.wallet.mapper.WalletPreferenceMapper;
import com.gameapi.wallet.mapper.WalletSummaryMapper;
import com.gameapi.wallet.model.dto.WalletAccountLockRow;
import com.gameapi.wallet.model.dto.WalletAccountMutation;
import com.gameapi.wallet.model.dto.WalletFundsCommand;
import com.gameapi.wallet.model.dto.WalletFundsResult;
import com.gameapi.wallet.model.dto.WalletIdempotentSuccess;
import com.gameapi.wallet.model.entity.WalletIdempotentEntity;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 在用户分片事务内完成资金条件更新、流水与幂等。 */
public final class PlusWalletFundsStore implements WalletFundsStore {

    private final WalletAccountMapper accountMapper;
    private final WalletPreferenceMapper preferenceMapper;
    private final TransactionTemplate walletRoutingTx;
    private final WalletIdGenerator idGenerator;
    private final WalletFundsReleaseGuard releaseGuard;
    private final WalletFundsLedgerWriter ledgerWriter;
    private final WalletFundsReplay replay;

    /**
     * 构造资金存储。
     *
     * @param accountMapper 账户 Mapper
     * @param preferenceMapper 幂等 Mapper
     * @param summaryMapper 流水 Mapper
     * @param walletRoutingTx 路由事务
     * @param idGenerator ID 生成器
     */
    public PlusWalletFundsStore(
            WalletAccountMapper accountMapper,
            WalletPreferenceMapper preferenceMapper,
            WalletSummaryMapper summaryMapper,
            PlatformTransactionManager walletRoutingTx,
            WalletIdGenerator idGenerator) {
        this.accountMapper = accountMapper;
        this.preferenceMapper = preferenceMapper;
        this.walletRoutingTx = new TransactionTemplate(walletRoutingTx);
        this.idGenerator = idGenerator;
        this.releaseGuard = new WalletFundsReleaseGuard(preferenceMapper);
        this.ledgerWriter = new WalletFundsLedgerWriter(summaryMapper, idGenerator);
        this.replay = new WalletFundsReplay(accountMapper, preferenceMapper, ledgerWriter);
    }

    /**
     * 执行一笔资金动作。
     *
     * @param command 规范化命令
     * @return 成功结果
     */
    @Override
    public WalletFundsResult apply(WalletFundsCommand command) {
        WalletShardContext.setUserId(command.getUserId());
        try {
            return walletRoutingTx.execute(status -> applyInTx(command));
        } finally {
            WalletShardContext.clear();
        }
    }

    private WalletFundsResult applyInTx(WalletFundsCommand command) {
        WalletFundsResult replayed = replay.replayIfPresent(command);
        if (replayed != null) {
            return replayed;
        }
        WalletAccountLockRow account = lockAccount(command);
        assertNormal(account);
        releaseGuard.assertReleasable(command);
        WalletIdempotentEntity row = newProcessingRow(command);
        WalletFundsResult raced = replay.insertOrReplay(command, row);
        if (raced != null) {
            return raced;
        }
        return completeNew(command, account, row);
    }

    private WalletAccountLockRow lockAccount(WalletFundsCommand command) {
        WalletAccountLockRow account = accountMapper.lockAccount(command.accountKey());
        if (account == null || account.getAvailable() == null) {
            throw WalletFundsErrors.notFoundAccount();
        }
        return account;
    }

    private static void assertNormal(WalletAccountLockRow account) {
        if (account.getStatus() == null || account.getStatus() != AccountStatus.NORMAL.code()) {
            throw WalletFundsErrors.accountStatus();
        }
    }

    private WalletIdempotentEntity newProcessingRow(WalletFundsCommand command) {
        LocalDateTime now = utcNow();
        WalletIdempotentEntity row = new WalletIdempotentEntity();
        row.setId(idGenerator.nextId());
        row.setUserId(command.getUserId());
        row.setIdemKey(command.getIdemKey());
        row.setBizType(command.bizTypeName());
        row.setBizId(bizIdOf(command, row.getId()));
        row.setCurrency(command.currencyCode());
        row.setAmount(command.getAmountMinor());
        row.setDirection(command.directionCode());
        row.setStatus(WalletIdempotentStatus.PROCESSING.code());
        row.setResultCode(command.getHoldId() == null ? null : Long.toString(command.getHoldId()));
        row.setReason(command.getReason());
        row.setCreatedAt(now);
        row.setUpdatedAt(now);
        return row;
    }

    private String bizIdOf(WalletFundsCommand command, long rowId) {
        if (command.releaseAction()) {
            return Long.toString(rowId);
        }
        return command.getBizId();
    }

    private WalletFundsResult completeNew(
            WalletFundsCommand command, WalletAccountLockRow account, WalletIdempotentEntity row) {
        WalletAccountLockRow after = mutateBalance(command, account);
        Long ledgerId = ledgerWriter.writeIfNeeded(command, after, row);
        String resultCode = command.getHoldId() == null ? ApiCodes.OK.name() : Long.toString(command.getHoldId());
        preferenceMapper.markIdempotentSuccess(WalletIdempotentSuccess.builder()
                .id(row.getId())
                .ledgerId(ledgerId)
                .availableAfter(after.getAvailable())
                .resultCode(resultCode)
                .status(WalletIdempotentStatus.SUCCESS.code())
                .now(utcNow())
                .build());
        Long holdId = command.holdAction() ? row.getId() : command.getHoldId();
        return WalletFundsResult.builder()
                .ledgerId(ledgerId)
                .availableAfter(after.getAvailable())
                .lockedScAfter(WalletFundsLedgerWriter.frozenOf(after))
                .holdId(holdId)
                .build();
    }

    private WalletAccountLockRow mutateBalance(WalletFundsCommand command, WalletAccountLockRow account) {
        if (command.zeroAmount()) {
            return account;
        }
        int updated = updateBalance(command);
        if (updated != WalletFundsLimits.SINGLE_ROW) {
            throw WalletFundsErrors.insufficient();
        }
        return lockAccount(command);
    }

    private int updateBalance(WalletFundsCommand command) {
        WalletAccountMutation mutation = WalletAccountMutation.builder()
                .userId(command.getUserId())
                .currency(command.currencyCode())
                .amount(command.getAmountMinor())
                .status(AccountStatus.NORMAL.code())
                .now(utcNow())
                .build();
        WalletLedgerDirection direction = command.ledgerDirection();
        if (direction == WalletLedgerDirection.CREDIT) {
            return accountMapper.creditAvailable(mutation);
        }
        if (direction == WalletLedgerDirection.DEBIT) {
            return accountMapper.debitAvailable(mutation);
        }
        if (direction == WalletLedgerDirection.HOLD) {
            return accountMapper.holdAvailable(mutation);
        }
        return accountMapper.releaseFrozen(mutation);
    }

    private static LocalDateTime utcNow() {
        return LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
    }
}
