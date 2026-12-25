package com.gameapi.admin.constant;

/** 后台钱包配置、调账与异常队列的字段上限。 */
public final class WalletAdminLimits {

    /** 调账原因最大长度，对齐 wallet_idempotent.reason。 */
    public static final int ADJUST_REASON_MAX = 64;

    /** 配置与异常处理原因最大长度，对齐审计列。 */
    public static final int AUDIT_REASON_MAX = 255;

    /** Header 幂等键最大长度。 */
    public static final int IDEM_KEY_MAX = 128;

    /** 异常队列默认页大小。 */
    public static final int EXCEPTION_PAGE_DEFAULT = 20;

    /** 异常队列最大页大小。 */
    public static final int EXCEPTION_PAGE_MAX = 100;

    /** 配置值最大长度。 */
    public static final int CONFIG_VALUE_MAX = 255;

    /** Pending 上限最小值。 */
    public static final int PENDING_REDEEM_MIN = 1;

    /** Pending 上限最大值。 */
    public static final int PENDING_REDEEM_MAX = 100;

    /** 只读标记。 */
    public static final int READONLY_YES = 1;

    /** SC 小数位数。 */
    public static final int SC_SCALE = 2;

    /** 配置锁定查询列。 */
    public static final String CONFIG_LOCK_COLUMNS =
            "config_key, config_value, value_type, readonly_flag, config_version, updated_at";

    /** 异常审计前缀。 */
    public static final String EXCEPTION_AUDIT_PREFIX = "exceptionId=";

    private WalletAdminLimits() {
        // 禁止实例化。
    }

    /**
     * 返回合法页大小；非正数时回落到默认值。
     *
     * @param pageSize 请求页大小
     * @return 规范化页大小
     */
    public static int pageSizeOrDefault(int pageSize) {
        if (pageSize <= 0) {
            return EXCEPTION_PAGE_DEFAULT;
        }
        return pageSize;
    }
}
