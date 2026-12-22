package com.gameapi.boot.api.model.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.gameapi.boot.api.constant.WalletJsonFields;
import lombok.Builder;
import lombok.Getter;

/** 冻结 SC 响应。 */
@Getter
@Builder
public class WalletHoldVO {

    /** 冻结单号。 */
    @JsonProperty(WalletJsonFields.HOLD_ID)
    private final Long holdId;

    /** 冻结后 Locked SC。 */
    @JsonProperty(WalletJsonFields.LOCKED_SC_BALANCE)
    private final String lockedScBalance;
}
