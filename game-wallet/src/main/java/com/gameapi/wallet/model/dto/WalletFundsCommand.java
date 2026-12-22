package com.gameapi.wallet.model.dto;

import com.gameapi.common.enums.WalletCurrency;
import com.gameapi.wallet.constant.WalletFundsLimits;
import com.gameapi.wallet.enums.WalletBizType;
import com.gameapi.wallet.enums.WalletLedgerDirection;
import lombok.Builder;
import lombok.Getter;

/** 一笔内部资金动作的规范化命令。金额已换成最小单位。 */
@Getter
@Builder
public class WalletFundsCommand {

    /** 用户 ID。 */
    private final long userId;

    /** 币种。 */
    private final WalletCurrency currency;

    /** 最小单位金额，允许为 0。 */
    private final long amountMinor;

    /** 幂等键。 */
    private final String idemKey;

    /** 业务单号。 */
    private final String bizId;

    /** 业务类型。 */
    private final WalletBizType bizType;

    /** 资金方向。 */
    private final WalletLedgerDirection direction;

    /** 释放时指向的 hold ID。 */
    private final Long holdId;

    /** 释放原因，非释放动作为空。 */
    private final String reason;

    /**
     * 返回币种代码。
     *
     * @return 币种代码
     */
    public String currencyCode() {
        return currency.name();
    }

    /**
     * 返回业务类型名。
     *
     * @return 业务类型名
     */
    public String bizTypeName() {
        return bizType.name();
    }

    /**
     * 返回资金方向码。
     *
     * @return 方向码
     */
    public int directionCode() {
        return direction.code();
    }

    /**
     * 返回资金方向。
     *
     * @return 资金方向
     */
    public WalletLedgerDirection ledgerDirection() {
        return direction;
    }

    /**
     * 判断是否为零金额。
     *
     * @return 零金额时返回 true
     */
    public boolean zeroAmount() {
        return amountMinor == WalletFundsLimits.ZERO_AMOUNT;
    }

    /**
     * 判断是否为 Redeem 释放。
     *
     * @return 释放时返回 true
     */
    public boolean releaseAction() {
        return bizType == WalletBizType.REDEEM_RELEASE;
    }

    /**
     * 判断是否为 Redeem 冻结。
     *
     * @return 冻结时返回 true
     */
    public boolean holdAction() {
        return bizType == WalletBizType.REDEEM_HOLD;
    }

    /**
     * 构造账户定位键。
     *
     * @return 账户定位
     */
    public WalletAccountKey accountKey() {
        return new WalletAccountKey(userId, currencyCode());
    }

    /**
     * 构造幂等定位键。
     *
     * @return 幂等定位
     */
    public WalletIdempotentLookup idempotentLookup() {
        return new WalletIdempotentLookup(userId, idemKey);
    }
}
