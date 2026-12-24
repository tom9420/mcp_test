package com.gameapi.wallet.enums;

/** 钱包资金业务类型，写入幂等单与流水。 */
public enum WalletBizType {
    /** 内部入账。 */
    CREDIT,
    /** 内部扣减。 */
    DEBIT,
    /** Redeem 冻结。 */
    REDEEM_HOLD,
    /** Redeem 释放。 */
    REDEEM_RELEASE,
    /** 人工调账加款或扣款。 */
    MANUAL_ADJUST,
    /** 人工冻结。 */
    ADMIN_HOLD,
    /** 人工解冻。 */
    ADMIN_RELEASE
}
