package com.gameapi.wallet.model.dto;

import com.gameapi.common.enums.WalletCurrency;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

/** 后台人工调账资金命令。 */
@Getter
@Builder
public class WalletAdminFundsCommand {

    /** 用户 ID。 */
    private final long userId;

    /** 币种。 */
    private final WalletCurrency currency;

    /** 金额。 */
    private final BigDecimal amount;

    /** 调账单号，写入资金 biz_id。 */
    private final String adjustId;

    /** 资金幂等键，固定为 ADJUST:{adjustId}。 */
    private final String idempotencyKey;

    /** 调账原因。 */
    private final String reason;

    /** 解冻时指向的人工冻结单号。 */
    private final Long holdId;

    /**
     * 判断币种是否缺失。
     *
     * @return 缺失时返回 true
     */
    public boolean currencyMissing() {
        return currency == null;
    }

    /**
     * 判断是否为 GC。
     *
     * @return GC 时返回 true
     */
    public boolean gcCurrency() {
        return currency == WalletCurrency.GC;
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
