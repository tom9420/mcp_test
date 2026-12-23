package com.gameapi.user.constant;

/** 公开注册入参长度与协议版本格式。 */
public final class RegisterLimits {

    /** 协议版本最大长度。 */
    public static final int AGREEMENT_MAX_LENGTH = 64;

    /** 校验令牌最大长度。 */
    public static final int VERIFY_TOKEN_MAX_LENGTH = 64;

    /** 注册 IP 最大长度。 */
    public static final int REGISTER_IP_MAX_LENGTH = 64;

    /** 协议版本格式，与已发布配置一致。 */
    public static final String AGREEMENT_PATTERN = "^[0-9]+(\\.[0-9]+){1,3}$";

    /** 公开注册登录名前缀。 */
    public static final String PUBLIC_LOGIN_PREFIX = "u";

    private RegisterLimits() {
        // 禁止实例化。
    }

    /**
     * 判断协议版本格式是否合法。
     *
     * @param version 协议版本
     * @return 合法时返回 true
     */
    public static boolean agreementFormatOk(String version) {
        if (version == null) {
            return false;
        }
        String trimmed = version.trim();
        return !trimmed.isEmpty() && trimmed.length() <= AGREEMENT_MAX_LENGTH && trimmed.matches(AGREEMENT_PATTERN);
    }
}
