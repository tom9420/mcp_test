package com.gameapi.user.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.login.mapper.UserPasswordLockMapper;
import com.gameapi.user.model.dto.PasswordLockRecordDTO;
import com.gameapi.user.model.entity.UserPasswordLockEntity;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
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
        return LoginTxRetry.call(() -> transactionTemplate.execute(status -> mutateLocked(userId, mutator)));
    }

    private PasswordLockRecordDTO mutateLocked(long userId, PasswordLockMutator mutator) {
        UserPasswordLockEntity locked = lockExistingOrCreate(userId);
        PasswordLockRecordDTO next = mutator.apply(toLockRecord(locked));
        persistLock(next);
        return next;
    }

    private UserPasswordLockEntity lockExistingOrCreate(long userId) {
        UserPasswordLockEntity locked = lockMapper.lockByUserId(userId);
        if (locked != null) {
            return locked;
        }
        lockMapper.insertIgnore(userId, LocalDate.ofInstant(UtcTimes.now(), ZoneOffset.UTC), utcNow());
        locked = lockMapper.lockByUserId(userId);
        if (locked == null) {
            throw new IllegalStateException("password lock row missing");
        }
        return locked;
    }

    private void persistLock(PasswordLockRecordDTO next) {
        LambdaUpdateWrapper<UserPasswordLockEntity> update = new LambdaUpdateWrapper<>();
        update.eq(UserPasswordLockEntity::getUserId, next.getUserId())
                .set(UserPasswordLockEntity::getFailCount, next.getFailCount())
                .set(UserPasswordLockEntity::getLockedUntil, next.getLockedUntil())
                .set(UserPasswordLockEntity::getUtcDay, next.getUtcDay())
                .set(UserPasswordLockEntity::getUnlockCycleCount, next.getUnlockCycleCount())
                .set(UserPasswordLockEntity::getUpdatedAt, utcNow());
        lockMapper.update(null, update);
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
