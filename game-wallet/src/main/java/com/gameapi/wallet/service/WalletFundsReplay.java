package com.gameapi.wallet.service;

import com.gameapi.wallet.mapper.WalletAccountMapper;
import com.gameapi.wallet.mapper.WalletPreferenceMapper;
import com.gameapi.wallet.model.dto.WalletAccountLockRow;
import com.gameapi.wallet.model.dto.WalletFundsCommand;
import com.gameapi.wallet.model.dto.WalletFundsResult;
import com.gameapi.wallet.model.entity.WalletIdempotentEntity;
import java.util.List;
import org.springframework.dao.DataAccessException;

/** 按幂等键还原首次成功结果，并拒绝冲突重试。 */
public final class WalletFundsReplay {

    private final WalletAccountMapper accountMapper;
    private final WalletPreferenceMapper preferenceMapper;
    private final WalletFundsLedgerWriter ledgerWriter;

    /**
     * 构造幂等重放。
     *
     * @param accountMapper 账户 Mapper
     * @param preferenceMapper 幂等 Mapper
     * @param ledgerWriter 流水读取
     */
    public WalletFundsReplay(
            WalletAccountMapper accountMapper,
            WalletPreferenceMapper preferenceMapper,
            WalletFundsLedgerWriter ledgerWriter) {
        this.accountMapper = accountMapper;
        this.preferenceMapper = preferenceMapper;
        this.ledgerWriter = ledgerWriter;
    }

    /**
     * 若已有幂等单则返回首次结果。
     *
     * @param command 资金命令
     * @return 首次结果，不存在时为空
     */
    public WalletFundsResult replayIfPresent(WalletFundsCommand command) {
        rejectCrossUserKey(command);
        WalletIdempotentEntity existing = preferenceMapper.findIdempotentByUserAndKey(command.idempotentLookup());
        if (existing == null) {
            return null;
        }
        return replayExisting(existing, command);
    }

    /**
     * 插入幂等单，唯一键冲突时改为重放。
     *
     * @param command 资金命令
     * @param row 处理中幂等单
     * @return 冲突后的首次结果，插入成功时为空
     */
    public WalletFundsResult insertOrReplay(WalletFundsCommand command, WalletIdempotentEntity row) {
        try {
            preferenceMapper.insertIdempotent(row);
            return null;
        } catch (DataAccessException ex) {
            if (!WalletFundsSupport.duplicate(ex)) {
                throw ex;
            }
            WalletFundsResult replayed = replayIfPresent(command);
            if (replayed == null) {
                throw ex;
            }
            return replayed;
        }
    }

    private void rejectCrossUserKey(WalletFundsCommand command) {
        List<WalletIdempotentEntity> rows = preferenceMapper.findIdempotentByKey(command.getIdemKey());
        for (WalletIdempotentEntity row : rows) {
            if (row.getUserId() != null && row.getUserId() != command.getUserId()) {
                throw WalletFundsErrors.conflict();
            }
        }
    }

    private WalletFundsResult replayExisting(WalletIdempotentEntity existing, WalletFundsCommand command) {
        if (!WalletFundsSupport.sameRequest(existing, command)) {
            throw WalletFundsErrors.conflict();
        }
        if (!WalletFundsSupport.success(existing)) {
            throw WalletFundsErrors.processing();
        }
        WalletAccountLockRow account = lockAccount(command);
        return WalletFundsSupport.replay(existing, firstLockedAfter(existing, account));
    }

    private long firstLockedAfter(WalletIdempotentEntity existing, WalletAccountLockRow account) {
        Long frozenAfter = ledgerWriter.frozenAfter(existing.getLedgerId());
        if (frozenAfter == null) {
            return WalletFundsLedgerWriter.frozenOf(account);
        }
        return frozenAfter;
    }

    private WalletAccountLockRow lockAccount(WalletFundsCommand command) {
        WalletAccountLockRow account = accountMapper.lockAccount(command.accountKey());
        if (account == null || account.getAvailable() == null) {
            throw WalletFundsErrors.notFoundAccount();
        }
        return account;
    }
}
