package com.gameapi.user.service;

import com.gameapi.common.enums.AccountStatus;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.mapper.UserAccountMapper;
import com.gameapi.user.model.entity.UserAccountEntity;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.support.TransactionTemplate;

/** 用户库首次绑定手机号写入。锁行与条件更新在同一事务内完成。 */
final class PlusPhoneBindWriter {

    private final UserAccountMapper accountMapper;
    private final TransactionTemplate transactionTemplate;

    /**
     * 构造绑定写入器。
     *
     * @param accountMapper 账户 Mapper
     * @param transactionTemplate 用户库事务模板
     */
    PlusPhoneBindWriter(UserAccountMapper accountMapper, TransactionTemplate transactionTemplate) {
        this.accountMapper = accountMapper;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * 首次绑定手机号。已绑定或号码被占用时失败。
     *
     * @param userId 用户 ID
     * @param countryCode 规范化国家码
     * @param phone 规范化手机号
     */
    void bindPhone(long userId, String countryCode, String phone) {
        try {
            LoginTxRetry.run(
                    () -> transactionTemplate.executeWithoutResult(status -> bindLocked(userId, countryCode, phone)));
        } catch (DuplicateKeyException ex) {
            throw occupiedPhone(ex);
        }
    }

    private void bindLocked(long userId, String countryCode, String phone) {
        requireBindable(accountMapper.lockByUserId(userId));
        LocalDateTime now = LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
        int updated = accountMapper.bindPhoneIfUnbound(userId, countryCode, phone, now);
        if (updated == 0) {
            throw BindFaults.alreadyBound();
        }
    }

    private static void requireBindable(UserAccountEntity locked) {
        if (locked == null) {
            throw LoginFaults.accountNotFound();
        }
        if (locked.getStatus() == null || locked.getStatus() != AccountStatus.NORMAL.code()) {
            throw LoginFaults.accountDisabled();
        }
        if (hasPhone(locked.getPhone())) {
            throw BindFaults.alreadyBound();
        }
    }

    private static boolean hasPhone(String phone) {
        return phone != null && !phone.isBlank();
    }

    private static RuntimeException occupiedPhone(DuplicateKeyException cause) {
        RuntimeException mapped = RegisterFaults.phoneExists();
        mapped.initCause(cause);
        return mapped;
    }
}
