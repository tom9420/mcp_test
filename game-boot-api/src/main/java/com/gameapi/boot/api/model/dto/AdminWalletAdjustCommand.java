package com.gameapi.boot.api.model.dto;

import com.gameapi.common.enums.WalletCurrency;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

/** 后台调账编排命令。 */
@Getter
@Builder
public class AdminWalletAdjustCommand {

    /** 用户 ID。 */
    private final long userId;

    /** 币种。 */
    private final WalletCurrency currency;

    /** 动作原文。 */
    private final String action;

    /** 金额。 */
    private final BigDecimal amount;

    /** 原因。 */
    private final String reason;

    /** 解冻目标 hold。 */
    private final Long holdId;

    /** Header 幂等键。 */
    private final String idempotencyKey;

    /**
     * 返回币种名。
     *
     * @return 币种名
     */
    public String currencyName() {
        return currency.name();
    }

    /**
     * 返回币种。
     *
     * @return 币种
     */
    public WalletCurrency walletCurrency() {
        return currency;
    }

    /**
     * 判断是否为 SC。
     *
     * @return SC 时返回 true
     */
    public boolean scCurrency() {
        return currency == WalletCurrency.SC;
    }
}
