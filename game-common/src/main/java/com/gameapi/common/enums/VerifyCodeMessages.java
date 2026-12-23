package com.gameapi.common.enums;

/** 验证码发送与校验的对外文案。 */
public enum VerifyCodeMessages {
    /** 验证码场景非法。 */
    CODE_SCENE_INVALID("scene is invalid"),
    /** 验证码目标非法。 */
    CODE_TARGET_INVALID("target is invalid"),
    /** 短信国家码必填。 */
    CODE_COUNTRY_REQUIRED("countryCode is required"),
    /** 验证码仍在冷却期。 */
    CODE_COOLDOWN("verification code is cooling down"),
    /** 验证码发送达到频控上限。 */
    CODE_RATE_LIMITED("verification code rate limit exceeded"),
    /** 对应登录或注册方式已关闭。 */
    CODE_METHOD_DISABLED("auth method is disabled"),
    /** 验证码错误、过期、作废或不匹配。 */
    CODE_INVALID("verification code is invalid"),
    /** 验证码发送通道失败。 */
    CODE_SEND_FAILED("verification code send failed"),
    /** 验证码存储不可用。 */
    CODE_STORE_UNAVAILABLE("verification code store is unavailable");

    private final String messageText;

    VerifyCodeMessages(String messageText) {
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
