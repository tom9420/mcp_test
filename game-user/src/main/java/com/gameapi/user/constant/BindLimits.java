package com.gameapi.user.constant;

/** 绑定手机号入参长度。 */
public final class BindLimits {

    /** 回跳地址最大长度。 */
    public static final int RETURN_URL_MAX_LENGTH = 512;

    /** 相对路径前缀。 */
    public static final String RETURN_URL_PREFIX = "/";

    /** 协议相对地址前缀，禁止回传。 */
    public static final String RETURN_URL_PROTOCOL_RELATIVE = "//";

    private BindLimits() {
        // 禁止实例化。
    }
}
