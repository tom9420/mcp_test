package com.gameapi.user.service;

import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.login.mapper.UserPasswordLockMapper;
import com.gameapi.user.model.dto.PasswordLockRecordDTO;
import com.gameapi.user.model.entity.UserPasswordLockEntity;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.support.TransactionTemplate;

/** 密码锁定行的加锁读写。 */
final class PlusPasswordLockAccess {

    private final UserPasswordLockMapper lockMapper;
    private final TransactionTemplate transactionTemplate;

    /**
     * 构造锁定访问。
     *
     * @param lockMapper 锁定 Mapper
     * @param transactionTemplate 事务模板
     */
    PlusPasswordLockAccess(UserPasswordLockMapper lockMapper, TransactionTemplate transactionTemplate) {
        this.lockMapper = lockMapper;
        this.transactionTemplate = transactionTemplate;
    }

    PasswordLockRecordDTO mutate(long userId, PasswordLockMutator mutator) {
        return transactionTemplate.execute(status -> mutateLocked(userId, mutator));
    }

    private PasswordLockRecordDTO mutateLocked(long userId, PasswordLockMutator mutator) {
        ensureLockRow(userId);
        UserPasswordLockEntity locked = lockMapper.lockByUserId(userId);
        if (locked == null) {
            throw new IllegalStateException("password lock row missing");
        }
        PasswordLockRecordDTO next = mutator.apply(toLockRecord(locked));
        persistLock(next);
        return next;
    }

    private void ensureLockRow(long userId) {
        if (lockMapper.selectById(userId) != null) {
            return;
        }
        UserPasswordLockEntity row = new UserPasswordLockEntity();
        row.setUserId(userId);
        row.setFailCount(0);
        row.setLockedUntil(null);
        row.setUtcDay(LocalDate.ofInstant(UtcTimes.now(), ZoneOffset.UTC));
        row.setUnlockCycleCount(0);
        row.setUpdatedAt(utcNow());
        try {
            lockMapper.insert(row);
        } catch (DuplicateKeyException ex) {
            if (lockMapper.selectById(userId) == null) {
                throw ex;
            }
        }
    }

    private void persistLock(PasswordLockRecordDTO next) {
        UserPasswordLockEntity row = new UserPasswordLockEntity();
        row.setUserId(next.getUserId());
        row.setFailCount(next.getFailCount());
        row.setLockedUntil(next.getLockedUntil());
        row.setUtcDay(next.getUtcDay());
        row.setUnlockCycleCount(next.getUnlockCycleCount());
        row.setUpdatedAt(utcNow());
        lockMapper.updateById(row);
    }

    private static PasswordLockRecordDTO toLockRecord(UserPasswordLockEntity row) {
        return PasswordLockRecordDTO.builder()
                .userId(row.getUserId())
                .failCount(row.getFailCount() == null ? 0 : row.getFailCount())
                .lockedUntil(row.getLockedUntil())
                .utcDay(row.getUtcDay())
                .unlockCycleCount(row.getUnlockCycleCount() == null ? 0 : row.getUnlockCycleCount())
                .build();
    }

    private static LocalDateTime utcNow() {
        return LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
    }
}
