package com.gameapi.wallet.model.dto;

import com.gameapi.common.enums.WalletCurrency;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

/** 入账或扣减命令。 */
@Getter
@Builder
public class WalletCreditCommand {

    /** 用户 ID。 */
    private final long userId;

    /** 币种。 */
    private final WalletCurrency currency;

    /** 金额。 */
    private final BigDecimal amount;

    /** 来源单号。 */
    private final String sourceId;

    /** 幂等键。 */
    private final String idempotencyKey;

    /**
     * 判断是否为 GC。
     *
     * @return GC 时返回 true
     */
    public boolean gcCurrency() {
        return currency == WalletCurrency.GC;
    }
}
