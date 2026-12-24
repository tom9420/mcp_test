package com.gameapi.common.enums;

/** 用户侧银行卡绑定的稳定结果码。 */
public enum BankCardApiCodes implements ApiCode {
    /** 当前用户已绑定银行卡。 */
    BANK_CARD_ALREADY_BOUND,
    /** 当前用户尚未绑定银行卡。 */
    BANK_CARD_NOT_BOUND,
    /** 银行卡不存在或不属于当前用户。 */
    BANK_CARD_NOT_FOUND,
    /** 更换申请正在审核中。 */
    BANK_CARD_REPLACE_PENDING
}
