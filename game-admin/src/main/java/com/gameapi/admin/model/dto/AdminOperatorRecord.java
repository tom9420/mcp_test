package com.gameapi.admin.model.dto;

import com.gameapi.admin.enums.AdminAccountStatus;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

/** 后台操作员内部记录。 */
@Getter
@Builder
public class AdminOperatorRecord {

    /** 操作员 ID。 */
    private final long operatorId;

    /** 登录名。 */
    private final String loginName;

    /** 密码哈希。 */
    private final String passwordHash;

    /** 账号状态。 */
    private final int status;

    /** 连续失败次数。 */
    private final int failedCount;

    /** 锁定截止时间。 */
    private final LocalDateTime lockedUntil;

    /** Token 版本。 */
    private final int tokenVersion;

    /**
     * 判断账号在指定时刻是否仍锁定。
     *
     * @param now 当前 UTC 时间
     * @return 仍锁定时返回 true
     */
    public boolean lockedAt(LocalDateTime now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    /**
     * 判断账号是否停用。
     *
     * @return 停用时返回 true
     */
    public boolean disabled() {
        return status != AdminAccountStatus.NORMAL.code();
    }

    /**
     * 返回递增后的 Token 版本。
     *
     * @return 下一版本
     */
    public int nextTokenVersion() {
        return tokenVersion + 1;
    }
}
