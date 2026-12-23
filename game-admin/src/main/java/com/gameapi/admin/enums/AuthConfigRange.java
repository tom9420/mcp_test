package com.gameapi.admin.enums;

/** 整数配置的合法闭区间。 */
public enum AuthConfigRange {
    /** 非整数键不使用区间。 */
    NONE(0, 0),
    /** 频控次数上限。 */
    LIMIT(1, 10_000),
    /** 冷却秒数。 */
    COOLDOWN(1, 3_600),
    /** 验证码有效期秒数。 */
    TTL(60, 86_400),
    /** 配置版本。 */
    VERSION(1, 1_000_000),
    /** 固定密码最小长度。 */
    FIXED_PASSWORD_MIN(8, 8),
    /** 固定密码最大长度。 */
    FIXED_PASSWORD_MAX(32, 32),
    /** 固定密码锁定次数。 */
    FIXED_LOCK_COUNT(5, 5),
    /** 固定密码锁定分钟。 */
    FIXED_LOCK_MINUTES(15, 15),
    /** 固定每日解锁周期。 */
    FIXED_UNLOCK_CYCLES(3, 3),
    /** 固定验证码作废次数。 */
    FIXED_CODE_FAIL(5, 5);

    private final int minBound;
    private final int maxBound;

    AuthConfigRange(int minBound, int maxBound) {
        this.minBound = minBound;
        this.maxBound = maxBound;
    }

    /**
     * 返回下限。
     *
     * @return 下限
     */
    public int minValue() {
        return minBound;
    }

    /**
     * 返回上限。
     *
     * @return 上限
     */
    public int maxValue() {
        return maxBound;
    }
}
