package com.gameapi.wallet.constant;

/** C 端资金历史与交易记录查询上限。 */
public final class WalletQueryLimits {

    /** 默认查询天数。 */
    public static final int DEFAULT_WINDOW_DAYS = 30;

    /** 最大查询天数。 */
    public static final int MAX_WINDOW_DAYS = 90;

    /** 默认页码。 */
    public static final int DEFAULT_PAGE = 1;

    /** 默认每页条数。 */
    public static final int DEFAULT_PAGE_SIZE = 20;

    /** 每页条数上限。 */
    public static final int MAX_PAGE_SIZE = 50;

    /** 页码上限，避免无界深分页。 */
    public static final int MAX_PAGE = 100;

    /** 游戏名反查 game_id 的 IN 列表上限。 */
    public static final int GAME_ID_IN_MAX = 50;

    /** 单用户时间窗内游戏注单读取上限。 */
    public static final int GAME_ORDER_SCAN_MAX = 500;

    /** 成功流水状态。 */
    public static final String STATUS_SUCCESS = "SUCCESS";

    /** 处理中。 */
    public static final String STATUS_PENDING = "PENDING";

    /** 已取消。 */
    public static final String STATUS_CANCELLED = "CANCELLED";

    /** UTC 日历日格式长度。 */
    public static final int DATE_TEXT_LENGTH = 10;

    private WalletQueryLimits() {
        // 禁止实例化。
    }

    /**
     * 判断文本非空。
     *
     * @param value 文本
     * @return 非空时返回 true
     */
    public static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    /**
     * 空白文本转为 null。
     *
     * @param value 文本
     * @return 非空原文或 null
     */
    public static String blankToNull(String value) {
        return hasText(value) ? value : null;
    }

    /**
     * 判断状态过滤是否排除成功记录。
     *
     * @param status 状态过滤
     * @return 非成功过滤时返回 true
     */
    public static boolean nonSuccessStatus(String status) {
        return hasText(status) && !STATUS_SUCCESS.equals(status);
    }
}
