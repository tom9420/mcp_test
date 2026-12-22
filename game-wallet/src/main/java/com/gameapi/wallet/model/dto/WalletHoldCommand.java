package com.gameapi.wallet.model.dto;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

/** 冻结 SC 命令。 */
@Getter
@Builder
public class WalletHoldCommand {

    /** 用户 ID。 */
    private final long userId;

    /** 金额。 */
    private final BigDecimal amount;

    /** Redeem 订单号。 */
    private final String redeemOrderId;
}
