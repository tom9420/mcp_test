package com.gameapi.user.service;

import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.bank.mapper.UserBankCardMapper;
import com.gameapi.user.bank.mapper.UserBankCardReplaceMapper;
import com.gameapi.user.model.dto.BankCardInsertDTO;
import com.gameapi.user.model.dto.BankCardRecordDTO;
import com.gameapi.user.model.dto.BankCardReplaceInsertDTO;
import com.gameapi.user.model.dto.BankCardReplaceRecordDTO;
import com.gameapi.user.model.entity.UserBankCardEntity;
import com.gameapi.user.model.entity.UserBankCardReplaceEntity;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.support.TransactionTemplate;

/** 通过 MyBatis-Plus 读写用户银行卡。 */
public final class PlusBankCardStore implements BankCardStore {

    private final UserBankCardMapper cardMapper;

    private final UserBankCardReplaceMapper replaceMapper;

    private final TransactionTemplate transactionTemplate;

    /**
     * 构造银行卡存储。
     *
     * @param cardMapper 银行卡 Mapper
     * @param replaceMapper 更换申请 Mapper
     * @param transactionTemplate 用户库事务模板
     */
    public PlusBankCardStore(
            UserBankCardMapper cardMapper,
            UserBankCardReplaceMapper replaceMapper,
            TransactionTemplate transactionTemplate) {
        this.cardMapper = cardMapper;
        this.replaceMapper = replaceMapper;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public Optional<BankCardRecordDTO> findCardByUserId(long userId) {
        UserBankCardEntity entity = cardMapper.findViewByUserId(userId);
        if (entity == null) {
            return Optional.empty();
        }
        return Optional.of(BankCardRows.toCard(entity));
    }

    @Override
    public Optional<BankCardReplaceRecordDTO> findPendingReplace(long userId) {
        UserBankCardReplaceEntity entity = replaceMapper.findPendingByUserId(userId);
        if (entity == null) {
            return Optional.empty();
        }
        return Optional.of(BankCardRows.toReplace(entity));
    }

    @Override
    public void insertCard(BankCardInsertDTO insert) {
        try {
            cardMapper.insert(BankCardRows.toCardEntity(insert, nowUtc()));
        } catch (DuplicateKeyException ex) {
            throw withCause(BankCardFaults.alreadyBound(), ex);
        }
    }

    @Override
    public BankCardReplaceRecordDTO insertReplace(BankCardReplaceInsertDTO insert) {
        BankCardReplaceRecordDTO created = transactionTemplate.execute(status -> insertReplaceInTx(insert));
        if (created == null) {
            throw new IllegalStateException("bank card replace insert returned empty");
        }
        return created;
    }

    private BankCardReplaceRecordDTO insertReplaceInTx(BankCardReplaceInsertDTO insert) {
        requireOwnedCard(insert);
        if (replaceMapper.findPendingByUserId(insert.getUserId()) != null) {
            throw BankCardFaults.replacePending();
        }
        UserBankCardReplaceEntity entity = BankCardRows.toReplaceEntity(insert, nowUtc());
        try {
            replaceMapper.insert(entity);
        } catch (DuplicateKeyException ex) {
            throw withCause(BankCardFaults.replacePending(), ex);
        }
        return BankCardRows.toReplace(entity);
    }

    private void requireOwnedCard(BankCardReplaceInsertDTO insert) {
        UserBankCardEntity locked = cardMapper.lockByUserId(insert.getUserId());
        if (locked == null) {
            throw BankCardFaults.notBound();
        }
        if (locked.getBankCardId() == null || locked.getBankCardId() != insert.getBankCardId()) {
            throw BankCardFaults.notFound();
        }
    }

    private static RuntimeException withCause(RuntimeException mapped, DuplicateKeyException cause) {
        mapped.initCause(cause);
        return mapped;
    }

    private static LocalDateTime nowUtc() {
        return LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
    }
}
