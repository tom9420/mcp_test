package com.gameapi.boot.api.model.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.gameapi.boot.api.constant.WalletJsonFields;
import lombok.Builder;
import lombok.Getter;

/** 释放 Locked SC 响应。 */
@Getter
@Builder
public class WalletReleaseVO {

    /** 释放后可用 SC。 */
    @JsonProperty(WalletJsonFields.SC_BALANCE)
    private final String scBalance;

    /** 释放后 Locked SC。 */
    @JsonProperty(WalletJsonFields.LOCKED_SC_BALANCE)
    private final String lockedScBalance;
}
