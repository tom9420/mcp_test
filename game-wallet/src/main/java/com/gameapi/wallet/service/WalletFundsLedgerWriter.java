package com.gameapi.wallet.service;

import com.gameapi.common.util.UtcTimes;
import com.gameapi.wallet.mapper.WalletSummaryMapper;
import com.gameapi.wallet.model.dto.WalletAccountLockRow;
import com.gameapi.wallet.model.dto.WalletFundsCommand;
import com.gameapi.wallet.model.entity.WalletIdempotentEntity;
import com.gameapi.wallet.model.entity.WalletLedgerEntity;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** 非零资金变动写入流水；零元不写流水。 */
public final class WalletFundsLedgerWriter {

    private final WalletSummaryMapper summaryMapper;
    private final WalletIdGenerator idGenerator;

    /**
     * 构造流水写入器。
     *
     * @param summaryMapper 流水 Mapper
     * @param idGenerator ID 生成器
     */
    public WalletFundsLedgerWriter(WalletSummaryMapper summaryMapper, WalletIdGenerator idGenerator) {
        this.summaryMapper = summaryMapper;
        this.idGenerator = idGenerator;
    }

    /**
     * 金额大于零时写入流水。
     *
     * @param command 资金命令
     * @param after 变动后账户
     * @param row 幂等单
     * @return 流水 ID，零元时为空
     */
    public Long writeIfNeeded(WalletFundsCommand command, WalletAccountLockRow after, WalletIdempotentEntity row) {
        if (command.zeroAmount()) {
            return null;
        }
        WalletLedgerEntity ledger = new WalletLedgerEntity();
        ledger.setLedgerId(idGenerator.nextId());
        ledger.setUserId(command.getUserId());
        ledger.setCurrency(command.currencyCode());
        ledger.setBizType(command.bizTypeName());
        ledger.setBizId(row.getBizId());
        ledger.setDirection(command.directionCode());
        ledger.setAmount(command.getAmountMinor());
        ledger.setAvailableAfter(after.getAvailable());
        ledger.setFrozenAfter(frozenOf(after));
        ledger.setCreatedAt(utcNow());
        summaryMapper.insertLedger(ledger);
        return ledger.getLedgerId();
    }

    /**
     * 读取首次成功流水上的冻结余额。
     *
     * @param ledgerId 流水 ID
     * @return 冻结余额，缺失时为空
     */
    public Long frozenAfter(Long ledgerId) {
        if (ledgerId == null) {
            return null;
        }
        WalletLedgerEntity ledger = summaryMapper.findLedgerById(ledgerId);
        if (ledger == null) {
            return null;
        }
        return ledger.getFrozenAfter();
    }

    static long frozenOf(WalletAccountLockRow account) {
        return account.getFrozen() == null ? 0L : account.getFrozen();
    }

    private static LocalDateTime utcNow() {
        return LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
    }
}
