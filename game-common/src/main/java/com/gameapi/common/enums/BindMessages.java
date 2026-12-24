package com.gameapi.common.enums;

/** 绑定手机号与登录后弹窗的对外文案。 */
public enum BindMessages {
    /** 绑定校验令牌无效。 */
    BIND_TOKEN_INVALID("bind verifyToken is invalid"),
    /** 当前账号已绑定手机号。 */
    PHONE_ALREADY_BOUND("phone is already bound"),
    /** 回跳地址非法。 */
    RETURN_URL_INVALID("returnUrl is invalid"),
    /** 登录后入口来源非法。 */
    ENTRY_SOURCE_INVALID("entrySource is invalid");

    private final String messageText;

    BindMessages(String messageText) {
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
