package com.gameapi.wallet.constant;

import java.time.LocalDateTime;

/** 后台内部冻结查询的时间窗与分页上限。 */
public final class WalletFreezeLimits {

    /** 默认时间窗天数。 */
    public static final int DEFAULT_WINDOW_DAYS = 30;

    /** 最大时间窗天数。 */
    public static final int MAX_WINDOW_DAYS = 90;

    /** 默认页码。 */
    public static final int DEFAULT_PAGE = 1;

    /** 默认每页条数。 */
    public static final int DEFAULT_PAGE_SIZE = 20;

    /** 每页最大条数。 */
    public static final int MAX_PAGE_SIZE = 100;

    /** 最大页码。 */
    public static final int MAX_PAGE = 100;

    private WalletFreezeLimits() {
        // 禁止实例化。
    }

    /**
     * 判断时间窗是否超过上限。
     *
     * @param startAt 起点
     * @param endAt 终点
     * @return 超过 90 天时返回 true
     */
    public static boolean windowTooLong(LocalDateTime startAt, LocalDateTime endAt) {
        return startAt.plusDays(MAX_WINDOW_DAYS).isBefore(endAt);
    }
}
