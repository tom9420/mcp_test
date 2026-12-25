package com.gameapi.common.enums;

/** 后台钱包配置、调账与异常队列的错误文案。 */
public enum WalletApiMessages {
    /** 钱包配置键非法。 */
    CONFIG_KEY_INVALID("wallet config key is invalid"),
    /** 钱包配置值非法。 */
    CONFIG_VALUE_INVALID("wallet config value is invalid"),
    /** 钱包固定规则只读。 */
    CONFIG_READONLY("wallet config key is read-only"),
    /** 调账动作非法。 */
    ADJUST_ACTION_INVALID("wallet adjust action is invalid"),
    /** 人工冻结只支持 SC。 */
    ADMIN_HOLD_SC_ONLY("admin hold and release only support SC"),
    /** 异常记录不存在。 */
    EXCEPTION_NOT_FOUND("wallet exception not found"),
    /** 异常处理动作非法。 */
    EXCEPTION_ACTION_INVALID("wallet exception action is invalid");

    private final String messageText;

    WalletApiMessages(String messageText) {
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
