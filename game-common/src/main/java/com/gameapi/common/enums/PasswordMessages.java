package com.gameapi.common.enums;

/** 设置或找回邮箱密码的对外文案。 */
public enum PasswordMessages {
    /** 新密码不符合规则。 */
    PASSWORD_RULE_INVALID("password does not meet the published rules"),
    /** 两次密码不一致。 */
    PASSWORD_CONFIRM_MISMATCH("password confirmation does not match"),
    /** 校验令牌无效。 */
    PASSWORD_TOKEN_INVALID("password verifyToken is invalid"),
    /** 来源非法。 */
    PASSWORD_SOURCE_INVALID("password source is invalid"),
    /** 账号未绑定邮箱。 */
    PASSWORD_EMAIL_REQUIRED("account email is required"),
    /** 邮箱与当前账号不一致。 */
    PASSWORD_EMAIL_MISMATCH("email does not match the current account");

    private final String messageText;

    PasswordMessages(String messageText) {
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
