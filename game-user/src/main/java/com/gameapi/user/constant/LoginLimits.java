package com.gameapi.user.constant;

/** 登录入参长度与脱敏边界。锁定次数与时长仍读取已发布配置。 */
public final class LoginLimits {

    /** 校验令牌最大长度。 */
    public static final int VERIFY_TOKEN_MAX_LENGTH = 64;

    /** 密码最大长度，与固定规则上限一致。 */
    public static final int PASSWORD_MAX_LENGTH = 32;

    /** 第三方授权码或令牌最大长度。 */
    public static final int OAUTH_SECRET_MAX_LENGTH = 4096;

    /** 第三方登录 state 最大长度。 */
    public static final int OAUTH_STATE_MAX_LENGTH = 128;

    /** PKCE code_verifier 最大长度。 */
    public static final int OAUTH_VERIFIER_MAX_LENGTH = 128;

    /** 第三方平台用户 ID 最大长度。 */
    public static final int PROVIDER_USER_ID_MAX_LENGTH = 128;

    /** 设备号最大长度。 */
    public static final int DEVICE_ID_MAX_LENGTH = 128;

    /** 平台最大长度。 */
    public static final int PLATFORM_MAX_LENGTH = 32;

    /** 手机号脱敏保留末尾位数。 */
    public static final int PHONE_MASK_KEEP = 4;

    /** 邮箱本地部分脱敏时保留的首字符数。 */
    public static final int EMAIL_MASK_KEEP = 1;

    private LoginLimits() {
        // 禁止实例化。
    }

    /**
     * 判断字符串是否有可见内容。
     *
     * @param value 原始值
     * @return 非空白时返回 true
     */
    public static boolean present(String value) {
        return value != null && !value.isBlank();
    }

    /**
     * 判断字符串是否超过上限。
     *
     * @param value 原始值
     * @param maxLength 最大长度
     * @return 超长时返回 true
     */
    public static boolean tooLong(String value, int maxLength) {
        return value != null && value.length() > maxLength;
    }
}
