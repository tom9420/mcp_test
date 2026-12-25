package com.gameapi.common.enums;

/** 用户侧银行卡绑定的稳定错误文案。 */
public enum BankCardMessages {
    /** 已绑定银行卡。 */
    ALREADY_BOUND("bank card already bound"),
    /** 尚未绑定银行卡。 */
    NOT_BOUND("bank card is not bound"),
    /** 银行卡不存在。 */
    NOT_FOUND("bank card not found"),
    /** 更换申请审核中。 */
    REPLACE_PENDING("bank card replace request is already reviewing"),
    /** 持卡人非法。 */
    HOLDER_INVALID("holder is invalid"),
    /** 银行名非法。 */
    BANK_NAME_INVALID("bankName is invalid"),
    /** Routing 非法。 */
    ROUTING_INVALID("routingNumber is invalid"),
    /** 账号非法。 */
    ACCOUNT_INVALID("accountNumber is invalid"),
    /** 更换原因非法。 */
    REASON_INVALID("reason is invalid"),
    /** 银行卡 ID 非法。 */
    CARD_ID_INVALID("bankCardId is invalid");

    private final String messageText;

    BankCardMessages(String messageText) {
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
