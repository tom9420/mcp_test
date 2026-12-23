package com.gameapi.admin.enums;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;
import java.util.Locale;

/** 登录注册配置键目录。 */
public enum AuthConfigKey {
    /** 发布版本，只读元数据。 */
    CONFIG_VERSION("auth.meta.configVersion", AuthConfigValueType.INT, true, "1", AuthConfigRange.VERSION),
    /** 手机号注册开关。 */
    PHONE_REGISTER("phoneRegister", AuthConfigValueType.BOOL, false, enabled(), AuthConfigRange.NONE),
    /** 手机验证码登录开关。 */
    PHONE_LOGIN("phoneLogin", AuthConfigValueType.BOOL, false, enabled(), AuthConfigRange.NONE),
    /** 邮箱注册开关。 */
    EMAIL_REGISTER("emailRegister", AuthConfigValueType.BOOL, false, enabled(), AuthConfigRange.NONE),
    /** 邮箱验证码登录开关。 */
    EMAIL_CODE_LOGIN("emailCodeLogin", AuthConfigValueType.BOOL, false, enabled(), AuthConfigRange.NONE),
    /** 邮箱密码登录开关。 */
    EMAIL_PASSWORD_LOGIN("emailPasswordLogin", AuthConfigValueType.BOOL, false, enabled(), AuthConfigRange.NONE),
    /** Google 登录开关。 */
    GOOGLE_LOGIN("googleLogin", AuthConfigValueType.BOOL, false, enabled(), AuthConfigRange.NONE),
    /** Facebook 登录开关。 */
    FACEBOOK_LOGIN("facebookLogin", AuthConfigValueType.BOOL, false, enabled(), AuthConfigRange.NONE),
    /** X 登录开关。 */
    X_LOGIN("xLogin", AuthConfigValueType.BOOL, false, enabled(), AuthConfigRange.NONE),
    /** TikTok 登录开关。 */
    TIKTOK_LOGIN("tiktokLogin", AuthConfigValueType.BOOL, false, enabled(), AuthConfigRange.NONE),
    /** Apple 登录开关。 */
    APPLE_LOGIN("appleLogin", AuthConfigValueType.BOOL, false, enabled(), AuthConfigRange.NONE),
    /** 短信账号每小时上限。 */
    SMS_ACCOUNT_HOURLY("smsAccountHourly", AuthConfigValueType.INT, false, "5", AuthConfigRange.LIMIT),
    /** 短信账号每日上限。 */
    SMS_ACCOUNT_DAILY("smsAccountDaily", AuthConfigValueType.INT, false, "20", AuthConfigRange.LIMIT),
    /** 短信 IP 每小时上限。 */
    SMS_IP_HOURLY("smsIpHourly", AuthConfigValueType.INT, false, "50", AuthConfigRange.LIMIT),
    /** 短信设备每小时上限。 */
    SMS_DEVICE_HOURLY("smsDeviceHourly", AuthConfigValueType.INT, false, "20", AuthConfigRange.LIMIT),
    /** 短信冷却秒数。 */
    SMS_COOLDOWN_SECONDS("smsCooldownSeconds", AuthConfigValueType.INT, false, "60", AuthConfigRange.COOLDOWN),
    /** 短信有效期秒数。 */
    SMS_TTL_SECONDS("smsTtlSeconds", AuthConfigValueType.INT, false, "600", AuthConfigRange.TTL),
    /** 短信日满后不自动加次数。 */
    SMS_DAILY_FULL_NO_AUTO(
            "smsDailyFullNoAutoIncrease", AuthConfigValueType.BOOL, false, enabled(), AuthConfigRange.NONE),
    /** 邮箱账号每小时上限。 */
    EMAIL_ACCOUNT_HOURLY("emailAccountHourly", AuthConfigValueType.INT, false, "5", AuthConfigRange.LIMIT),
    /** 邮箱账号每日上限。 */
    EMAIL_ACCOUNT_DAILY("emailAccountDaily", AuthConfigValueType.INT, false, "20", AuthConfigRange.LIMIT),
    /** 邮箱 IP 每小时上限。 */
    EMAIL_IP_HOURLY("emailIpHourly", AuthConfigValueType.INT, false, "50", AuthConfigRange.LIMIT),
    /** 邮箱设备每小时上限。 */
    EMAIL_DEVICE_HOURLY("emailDeviceHourly", AuthConfigValueType.INT, false, "20", AuthConfigRange.LIMIT),
    /** 邮箱冷却秒数。 */
    EMAIL_COOLDOWN_SECONDS("emailCooldownSeconds", AuthConfigValueType.INT, false, "60", AuthConfigRange.COOLDOWN),
    /** 邮箱有效期秒数。 */
    EMAIL_TTL_SECONDS("emailTtlSeconds", AuthConfigValueType.INT, false, "600", AuthConfigRange.TTL),
    /** 邮箱日满后不自动加次数。 */
    EMAIL_DAILY_FULL_NO_AUTO(
            "emailDailyFullNoAutoIncrease", AuthConfigValueType.BOOL, false, enabled(), AuthConfigRange.NONE),
    /** 当前协议版本。 */
    AGREEMENT_VERSION("agreementVersion", AuthConfigValueType.STRING, false, "1.0.0", AuthConfigRange.NONE),
    /** 手机号注册不采集密码。 */
    PHONE_REGISTER_NO_PASSWORD(
            "phoneRegisterNoPassword", AuthConfigValueType.BOOL, true, enabled(), AuthConfigRange.NONE),
    /** 邮箱注册不强制密码。 */
    EMAIL_REGISTER_PASSWORD_OPTIONAL(
            "emailRegisterPasswordOptional", AuthConfigValueType.BOOL, true, enabled(), AuthConfigRange.NONE),
    /** 未注册手机号不自动注册。 */
    PHONE_LOGIN_NO_AUTO_REGISTER(
            "phoneLoginNoAutoRegister", AuthConfigValueType.BOOL, true, enabled(), AuthConfigRange.NONE),
    /** 密码最小长度。 */
    PASSWORD_MIN_LENGTH("passwordMinLength", AuthConfigValueType.INT, true, "8", AuthConfigRange.FIXED_PASSWORD_MIN),
    /** 密码最大长度。 */
    PASSWORD_MAX_LENGTH("passwordMaxLength", AuthConfigValueType.INT, true, "32", AuthConfigRange.FIXED_PASSWORD_MAX),
    /** 密码须含字母和数字。 */
    PASSWORD_REQUIRE_LETTER_DIGIT(
            "passwordRequireLetterAndDigit", AuthConfigValueType.BOOL, true, enabled(), AuthConfigRange.NONE),
    /** 密码连续错误锁定次数。 */
    PASSWORD_FAIL_LOCK_COUNT(
            "passwordFailLockCount", AuthConfigValueType.INT, true, "5", AuthConfigRange.FIXED_LOCK_COUNT),
    /** 密码锁定分钟数。 */
    PASSWORD_FAIL_LOCK_MINUTES(
            "passwordFailLockMinutes", AuthConfigValueType.INT, true, "15", AuthConfigRange.FIXED_LOCK_MINUTES),
    /** 每日自动解锁周期数。 */
    PASSWORD_DAILY_UNLOCK_CYCLES(
            "passwordDailyUnlockCycles", AuthConfigValueType.INT, true, "3", AuthConfigRange.FIXED_UNLOCK_CYCLES),
    /** 密码锁定不影响验证码登录。 */
    PASSWORD_LOCK_KEEP_CODE_LOGIN(
            "passwordLockDoesNotAffectCodeLogin", AuthConfigValueType.BOOL, true, enabled(), AuthConfigRange.NONE),
    /** 验证码错误作废次数。 */
    CODE_FAIL_INVALIDATE_COUNT(
            "codeFailInvalidateCount", AuthConfigValueType.INT, true, "5", AuthConfigRange.FIXED_CODE_FAIL),
    /** 注册必须勾选协议。 */
    REGISTER_MUST_ACCEPT_AGREEMENT(
            "registerMustAcceptAgreement", AuthConfigValueType.BOOL, true, enabled(), AuthConfigRange.NONE);

    private static final int AGREEMENT_MAX_LENGTH = 64;

    private static final String AGREEMENT_PATTERN = "^[0-9]+(\\.[0-9]+){1,3}$";

    private final String keyName;
    private final AuthConfigValueType type;
    private final boolean readonlyFlag;
    private final String seedValue;
    private final AuthConfigRange intRange;

    AuthConfigKey(
            String configKey,
            AuthConfigValueType valueType,
            boolean readonly,
            String defaultValue,
            AuthConfigRange range) {
        this.keyName = configKey;
        this.type = valueType;
        this.readonlyFlag = readonly;
        this.seedValue = defaultValue;
        this.intRange = range;
    }

    /**
     * 返回落库键名。
     *
     * @return 配置键
     */
    public String key() {
        return keyName;
    }

    /**
     * 返回值类型。
     *
     * @return 类型
     */
    public AuthConfigValueType valueType() {
        return type;
    }

    /**
     * 是否固定只读。
     *
     * @return 只读时返回 true
     */
    public boolean readonly() {
        return readonlyFlag;
    }

    /**
     * 返回种子默认值。
     *
     * @return 默认值
     */
    public String defaultValue() {
        return seedValue;
    }

    /**
     * 返回整数下限。
     *
     * @return 下限
     */
    int minValue() {
        return intRange.minValue();
    }

    /**
     * 返回整数上限。
     *
     * @return 上限
     */
    int maxValue() {
        return intRange.maxValue();
    }

    /**
     * 协议版本最大长度。
     *
     * @return 最大长度
     */
    static int agreementMaxLength() {
        return AGREEMENT_MAX_LENGTH;
    }

    /**
     * 按键名查找目录项。
     *
     * @param configKey 配置键
     * @return 目录项，未知时返回 null
     */
    public static AuthConfigKey fromKey(String configKey) {
        if (configKey == null) {
            return null;
        }
        for (AuthConfigKey item : values()) {
            if (item.keyName.equals(configKey)) {
                return item;
            }
        }
        return null;
    }

    boolean loginSwitch() {
        return this == PHONE_LOGIN
                || this == EMAIL_CODE_LOGIN
                || this == EMAIL_PASSWORD_LOGIN
                || this == GOOGLE_LOGIN
                || this == FACEBOOK_LOGIN
                || this == X_LOGIN
                || this == TIKTOK_LOGIN
                || this == APPLE_LOGIN;
    }

    boolean registerSwitch() {
        return this == PHONE_REGISTER || this == EMAIL_REGISTER;
    }

    String normalized(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            throw invalidValue();
        }
        String trimmed = rawValue.trim();
        if (type == AuthConfigValueType.BOOL) {
            return normalizedBool(trimmed);
        }
        if (type == AuthConfigValueType.INT) {
            return normalizedInt(trimmed);
        }
        return normalizedString(trimmed);
    }

    private static String normalizedBool(String trimmed) {
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if ("true".equals(lower) || "false".equals(lower)) {
            return lower;
        }
        throw invalidValue();
    }

    private String normalizedInt(String trimmed) {
        int parsed;
        try {
            parsed = Integer.parseInt(trimmed);
        } catch (NumberFormatException ex) {
            ApiException invalid = invalidValue();
            invalid.initCause(ex);
            throw invalid;
        }
        if (parsed < minValue() || parsed > maxValue()) {
            throw invalidValue();
        }
        return Integer.toString(parsed);
    }

    private static String normalizedString(String trimmed) {
        if (trimmed.length() > agreementMaxLength() || !trimmed.matches(AGREEMENT_PATTERN)) {
            throw invalidValue();
        }
        return trimmed;
    }

    private static ApiException invalidValue() {
        return new ApiException(
                ApiCodes.BAD_REQUEST, ApiMessages.AUTH_CONFIG_VALUE_INVALID.text(), HttpURLConnection.HTTP_BAD_REQUEST);
    }

    private static String enabled() {
        return "true";
    }
}
