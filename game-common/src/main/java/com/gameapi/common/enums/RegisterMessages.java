package com.gameapi.common.enums;

/** 公开注册的对外文案。 */
public enum RegisterMessages {
    /** 注册不接收密码。 */
    REGISTER_PASSWORD_FORBIDDEN("password is not accepted for registration"),
    /** 未勾选注册协议。 */
    REGISTER_AGREEMENT_REQUIRED("agreement must be accepted"),
    /** 协议版本不匹配。 */
    REGISTER_AGREEMENT_MISMATCH("agreementVersion does not match the published version"),
    /** 注册校验令牌无效。 */
    REGISTER_TOKEN_INVALID("verifyToken is invalid"),
    /** 手机号已注册。 */
    PHONE_EXISTS("phone already registered"),
    /** 邮箱已注册。 */
    EMAIL_EXISTS("email already registered");

    private final String messageText;

    RegisterMessages(String messageText) {
        this.messageText = messageText;
    }

    /**
     * 返回对外文案。
     *
     * @return 文案
     */
    public String text() {
        return messageText;
    }
}
