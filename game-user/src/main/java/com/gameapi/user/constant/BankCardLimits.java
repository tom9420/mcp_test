package com.gameapi.user.constant;

/** 银行卡入参长度、字符与加密边界。 */
public final class BankCardLimits {

    /** 持卡人仅保留首字符时的长度。 */
    public static final int HOLDER_SINGLE_LENGTH = 1;

    /** 持卡人最短长度。 */
    public static final int HOLDER_MIN_LENGTH = 2;

    /** 持卡人最长长度，对齐 holder_masked 列宽。 */
    public static final int HOLDER_MAX_LENGTH = 64;

    /** 银行名最短长度。 */
    public static final int BANK_NAME_MIN_LENGTH = 2;

    /** 银行名最长长度。 */
    public static final int BANK_NAME_MAX_LENGTH = 64;

    /** Routing 固定位数。 */
    public static final int ROUTING_LENGTH = 9;

    /** 账号最短位数。 */
    public static final int ACCOUNT_MIN_LENGTH = 4;

    /** 账号最长位数。 */
    public static final int ACCOUNT_MAX_LENGTH = 17;

    /** 更换原因最短长度。 */
    public static final int REASON_MIN_LENGTH = 1;

    /** 更换原因最长长度。 */
    public static final int REASON_MAX_LENGTH = 200;

    /** 银行卡 ID 字符串最大长度。 */
    public static final int CARD_ID_MAX_LENGTH = 19;

    /** 展示保留末位数。 */
    public static final int LAST4_LENGTH = 4;

    /** AES 密钥字节数。 */
    public static final int AES_KEY_LENGTH = 32;

    /** GCM IV 字节数。 */
    public static final int GCM_IV_LENGTH = 12;

    /** GCM 认证标签位数。 */
    public static final int GCM_TAG_BITS = 128;

    /** 密文版本前缀。 */
    public static final String CIPHER_VERSION_PREFIX = "v1.";

    /** ABA 权重周期中的第二档下标。 */
    public static final int ABA_SLOT_MID = 1;

    /** ABA 校验权重 3。 */
    public static final int ABA_WEIGHT_HIGH = 3;

    /** ABA 校验权重 7。 */
    public static final int ABA_WEIGHT_MID = 7;

    /** ABA 校验模数。 */
    public static final int ABA_MODULUS = 10;

    /** Routing 权重周期。 */
    public static final int ABA_WEIGHT_CYCLE = 3;

    /** 控制字符上限（不含）。 */
    public static final int CONTROL_CHAR_LIMIT = 32;

    /** DEL 控制字符。 */
    public static final int DELETE_CHAR = 127;

    private BankCardLimits() {
        // 禁止实例化。
    }

    /**
     * 判断 Routing 是否为固定 9 位。
     *
     * @param routing Routing
     * @return 长度合法时返回 true
     */
    public static boolean routingLengthOk(String routing) {
        return routing != null && routing.length() == ROUTING_LENGTH;
    }
}
