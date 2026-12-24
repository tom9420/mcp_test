package com.gameapi.user.model.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

/** 密码登录锁定行。 */
@Getter
@Builder
public class PasswordLockRecordDTO {

    /** 用户 ID。 */
    private final long userId;

    /** 当前周期失败次数。 */
    private final int failCount;

    /** 锁定截止 UTC 时间，可空。 */
    private final LocalDateTime lockedUntil;

    /** UTC+0 自然日。 */
    private final LocalDate utcDay;

    /** 当日已开启的自动解锁周期数。 */
    private final int unlockCycleCount;

    /**
     * 判断当前是否仍处于锁定窗口。
     *
     * @param nowUtc 当前 UTC 时间
     * @return 锁定中返回 true
     */
    public boolean lockedAfter(LocalDateTime nowUtc) {
        return lockedUntil != null && lockedUntil.isAfter(nowUtc);
    }

    /**
     * 判断锁定窗口是否已经到期。
     *
     * @param nowUtc 当前 UTC 时间
     * @return 已到期返回 true
     */
    public boolean lockExpired(LocalDateTime nowUtc) {
        return lockedUntil != null && !lockedUntil.isAfter(nowUtc);
    }

    /**
     * 判断锁定行是否仍属于指定 UTC 自然日。
     *
     * @param today UTC 自然日
     * @return 同日返回 true
     */
    public boolean sameUtcDay(LocalDate today) {
        return utcDay != null && utcDay.equals(today);
    }

    /**
     * 返回锁定行所属 UTC 日的次日零点。
     *
     * @return 次日 UTC 零点
     */
    public LocalDateTime nextUtcMidnight() {
        return utcDay.plusDays(1).atStartOfDay();
    }
}
