package com.gameapi.user.service;

import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.model.dto.LoginPolicyDTO;
import com.gameapi.user.model.dto.PasswordLockRecordDTO;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** 密码失败锁定的 UTC+0 日切与周期规则。 */
public final class PasswordLockRules {

    private PasswordLockRules() {
        // 禁止实例化。
    }

    /**
     * 判断当前是否仍处于锁定窗口。
     *
     * @param current 当前锁定行
     * @param nowUtc 当前 UTC 时间
     * @return 锁定中返回 true
     */
    public static boolean lockedNow(PasswordLockRecordDTO current, LocalDateTime nowUtc) {
        return current.lockedAfter(nowUtc);
    }

    /**
     * 进入校验前按 UTC 日切与到期自动解锁整理状态。
     *
     * @param current 当前锁定行
     * @param nowUtc 当前 UTC 时间
     * @param dailyCycles 每日自动解锁周期
     * @return 整理后的锁定行
     */
    public static PasswordLockRecordDTO prepare(PasswordLockRecordDTO current, LocalDateTime nowUtc, int dailyCycles) {
        LocalDate today = nowUtc.toLocalDate();
        PasswordLockRecordDTO dayAligned = current;
        if (!current.sameUtcDay(today)) {
            dayAligned = PasswordLockRecordDTO.builder()
                    .userId(current.getUserId())
                    .failCount(0)
                    .lockedUntil(null)
                    .utcDay(today)
                    .unlockCycleCount(0)
                    .build();
        }
        if (dayAligned.lockExpired(nowUtc)) {
            if (dayAligned.getUnlockCycleCount() >= dailyCycles) {
                return PasswordLockRecordDTO.builder()
                        .userId(dayAligned.getUserId())
                        .failCount(dayAligned.getFailCount())
                        .lockedUntil(today.plusDays(1).atStartOfDay())
                        .utcDay(today)
                        .unlockCycleCount(dayAligned.getUnlockCycleCount())
                        .build();
            }
            return PasswordLockRecordDTO.builder()
                    .userId(dayAligned.getUserId())
                    .failCount(0)
                    .lockedUntil(null)
                    .utcDay(today)
                    .unlockCycleCount(dayAligned.getUnlockCycleCount())
                    .build();
        }
        return dayAligned;
    }

    /**
     * 记录一次密码失败，必要时进入锁定。
     *
     * @param current 当前锁定行
     * @param policy 已发布策略
     * @param nowUtc 当前 UTC 时间
     * @return 失败后的锁定行
     */
    public static PasswordLockRecordDTO recordFailure(
            PasswordLockRecordDTO current, LoginPolicyDTO policy, LocalDateTime nowUtc) {
        int nextFails = current.getFailCount() + 1;
        if (nextFails < policy.getPasswordFailLockCount()) {
            return PasswordLockRecordDTO.builder()
                    .userId(current.getUserId())
                    .failCount(nextFails)
                    .lockedUntil(current.getLockedUntil())
                    .utcDay(current.getUtcDay())
                    .unlockCycleCount(current.getUnlockCycleCount())
                    .build();
        }
        int nextCycles = current.getUnlockCycleCount() + 1;
        LocalDateTime lockedUntil = nowUtc.plusMinutes(policy.getPasswordFailLockMinutes());
        if (nextCycles >= policy.getPasswordDailyUnlockCycles()) {
            lockedUntil = current.nextUtcMidnight();
        }
        return PasswordLockRecordDTO.builder()
                .userId(current.getUserId())
                .failCount(nextFails)
                .lockedUntil(lockedUntil)
                .utcDay(current.getUtcDay())
                .unlockCycleCount(nextCycles)
                .build();
    }

    /**
     * 密码正确后清零失败计数与锁定。
     *
     * @param current 当前锁定行
     * @return 清零后的锁定行
     */
    public static PasswordLockRecordDTO clearOnSuccess(PasswordLockRecordDTO current) {
        return PasswordLockRecordDTO.builder()
                .userId(current.getUserId())
                .failCount(0)
                .lockedUntil(null)
                .utcDay(current.getUtcDay())
                .unlockCycleCount(0)
                .build();
    }

    /**
     * 当前 UTC 本地时间。
     *
     * @return UTC 本地时间
     */
    public static LocalDateTime utcNow() {
        return LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
    }
}
