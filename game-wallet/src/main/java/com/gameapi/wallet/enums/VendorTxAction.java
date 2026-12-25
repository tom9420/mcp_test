package com.gameapi.wallet.enums;

/** 第三方资金回调动作。 */
public enum VendorTxAction {
    /** 下注。 */
    BET,
    /** 派彩。 */
    PAYOUT,
    /** 取消。 */
    CANCEL,
    /** 回滚。 */
    ROLLBACK
}
