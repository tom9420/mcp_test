package com.gameapi.boot.api.model.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.gameapi.boot.api.constant.WalletJsonFields;
import lombok.Builder;
import lombok.Getter;

/** 入账或扣减响应。 */
@Getter
@Builder
public class WalletCreditVO {

    /** 流水 ID，零元成功时为空。 */
    @JsonProperty(WalletJsonFields.LEDGER_ID)
    private final Long ledgerId;

    /** 变动后可用余额。 */
    @JsonProperty(WalletJsonFields.BALANCE_AFTER)
    private final String balanceAfter;
}
