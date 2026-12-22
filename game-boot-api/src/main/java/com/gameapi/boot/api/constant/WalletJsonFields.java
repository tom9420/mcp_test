package com.gameapi.boot.api.constant;

/** 内部钱包资金接口的 JSON 字段名。 */
public final class WalletJsonFields {

    /** 用户 ID。 */
    public static final String USER_ID = "user_id";

    /** 来源单号。 */
    public static final String SOURCE_ID = "source_id";

    /** 幂等键。 */
    public static final String IDEMPOTENCY_KEY = "idempotency_key";

    /** Redeem 订单号。 */
    public static final String REDEEM_ORDER_ID = "redeem_order_id";

    /** 冻结单号。 */
    public static final String HOLD_ID = "hold_id";

    /** 流水 ID。 */
    public static final String LEDGER_ID = "ledger_id";

    /** 变动后可用余额。 */
    public static final String BALANCE_AFTER = "balance_after";

    /** Locked SC。 */
    public static final String LOCKED_SC_BALANCE = "locked_sc_balance";

    /** 可用 SC。 */
    public static final String SC_BALANCE = "sc_balance";

    private WalletJsonFields() {
        // 禁止实例化。
    }

    /**
     * 判断字段值是否已提供。
     *
     * @param value 字段值
     * @return 非空时返回 true
     */
    public static boolean present(String value) {
        return value != null && !value.isBlank();
    }
}
