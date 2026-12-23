package com.gameapi.user.constant;

/** 验证码工程默认常量。频控数值仍读取已发布配置。 */
public final class VerifyCodeLimits {

    /** 验证码位数。 */
    public static final int CODE_DIGITS = 6;

    /** 验证码数字上限（不含）。 */
    public static final int CODE_BOUND = 1_000_000;

    /** 发码短锁秒数。 */
    public static final int LOCK_TTL_SECONDS = 5;

    /** 手机号最少位数。 */
    public static final int PHONE_MIN_DIGITS = 4;

    /** 手机号最多位数。 */
    public static final int PHONE_MAX_DIGITS = 20;

    /** 国家码最少位数。 */
    public static final int COUNTRY_MIN_DIGITS = 1;

    /** 国家码最多位数。 */
    public static final int COUNTRY_MAX_DIGITS = 4;

    /** 邮箱最大长度。 */
    public static final int EMAIL_MAX_LENGTH = 128;

    /** Redis 键前缀。 */
    public static final String KEY_PREFIX = "game:auth:code:";

    private VerifyCodeLimits() {
        // 禁止实例化。
    }

    /**
     * 拼接带前缀的 Redis 键。
     *
     * @param suffix 键后缀
     * @return 完整键
     */
    public static String prefixed(String suffix) {
        return KEY_PREFIX + suffix;
    }

    /**
     * 判断国家码位数是否在允许范围。
     *
     * @param length 位数
     * @return 合法时返回 true
     */
    public static boolean countryLengthOk(int length) {
        return length >= COUNTRY_MIN_DIGITS && length <= COUNTRY_MAX_DIGITS;
    }

    /**
     * 判断手机号位数是否在允许范围。
     *
     * @param length 位数
     * @return 合法时返回 true
     */
    public static boolean phoneLengthOk(int length) {
        return length >= PHONE_MIN_DIGITS && length <= PHONE_MAX_DIGITS;
    }
}
