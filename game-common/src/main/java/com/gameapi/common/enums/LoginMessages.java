package com.gameapi.common.enums;

/** 公开登录的对外文案。 */
public enum LoginMessages {
    /** 登录校验令牌无效。 */
    LOGIN_TOKEN_INVALID("login verifyToken is invalid"),
    /** 账号尚未注册。 */
    LOGIN_ACCOUNT_NOT_FOUND("account is not registered"),
    /** 邮箱或密码不正确。 */
    LOGIN_PASSWORD_INVALID("email or password is incorrect"),
    /** 尚未设置密码。 */
    LOGIN_PASSWORD_NOT_SET("password is not set"),
    /** 密码登录已锁定。 */
    LOGIN_PASSWORD_LOCKED("password login is locked"),
    /** 账户不可登录。 */
    LOGIN_ACCOUNT_DISABLED("account is not available"),
    /** 第三方登录校验失败。 */
    LOGIN_OAUTH_INVALID("oauth credential is invalid"),
    /** 第三方提供方非法。 */
    LOGIN_OAUTH_PROVIDER_INVALID("provider is invalid");

    private final String messageText;

    LoginMessages(String messageText) {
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
