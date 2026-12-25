package com.gameapi.wallet.model.dto;

import lombok.Getter;
import lombok.Setter;

/** 流水可用余额投影。 */
@Getter
@Setter
public class WalletLedgerBalanceRow {

    /** 流水 ID。 */
    private Long ledgerId;

    /** 币种。 */
    private String currency;

    /** 方向。 */
    private Integer direction;

    /** 金额最小单位。 */
    private Long amount;

    /** 变动后可用余额。 */
    private Long availableAfter;
}
