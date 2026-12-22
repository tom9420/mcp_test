package com.gameapi.wallet.enums;

/** 钱包资金方向，对应幂等表注释。 */
public enum WalletLedgerDirection {
    /** 入账。 */
    CREDIT(1),
    /** 扣款。 */
    DEBIT(2),
    /** 冻结。 */
    HOLD(3),
    /** 解冻。 */
    RELEASE(4),
    /** 零元结算。 */
    ZERO(5);

    private final int directionCode;

    WalletLedgerDirection(int directionCode) {
        this.directionCode = directionCode;
    }

    /**
     * 返回落库方向值。
     *
     * @return 方向码
     */
    public int code() {
        return directionCode;
    }
}
