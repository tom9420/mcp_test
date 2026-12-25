package com.gameapi.user.constant;

/** 后台用户查询与限制入参上限。 */
public final class AdminUserLimits {

    /** 原因与备注最大长度，对齐限制表列宽。 */
    public static final int TEXT_MAX_LENGTH = 255;

    /** 默认页码。 */
    public static final int DEFAULT_PAGE = 1;

    /** 默认每页条数。 */
    public static final int DEFAULT_PAGE_SIZE = 20;

    /** 每页最大条数。 */
    public static final int MAX_PAGE_SIZE = 100;

    /** 最大页码，限制深分页。 */
    public static final int MAX_PAGE = 100;

    /** 施加限制的最短秒数。 */
    public static final long MIN_DURATION_SECONDS = 1L;

    /** 施加限制的最长秒数，十年。 */
    public static final long MAX_DURATION_SECONDS = 315_360_000L;

    /** 列表批量读取的用户上限，与最大页大小一致。 */
    public static final int LIST_BATCH_LIMIT = MAX_PAGE_SIZE;

    private AdminUserLimits() {
        // 禁止实例化。
    }

    /**
     * 判断文本是否超过限制列宽。
     *
     * @param value 原始文本
     * @return 超长时返回 true
     */
    public static boolean textTooLong(String value) {
        return value != null && value.length() > TEXT_MAX_LENGTH;
    }

    /**
     * 判断限制时长是否越界。
     *
     * @param durationSeconds 有效秒数
     * @return 越界时返回 true
     */
    public static boolean durationOutOfRange(long durationSeconds) {
        return durationSeconds < MIN_DURATION_SECONDS || durationSeconds > MAX_DURATION_SECONDS;
    }
}
