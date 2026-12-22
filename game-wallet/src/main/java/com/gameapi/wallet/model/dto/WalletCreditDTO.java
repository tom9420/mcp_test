package com.gameapi.wallet.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 入账或扣减成功结果。 */
@Getter
@Builder
public class WalletCreditDTO {

    /** 流水 ID，零元成功时为空。 */
    private final Long ledgerId;

    /** 变动后可用余额。 */
    private final String balanceAfter;
}
