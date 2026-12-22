package com.gameapi.wallet.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 冻结 SC 成功结果。 */
@Getter
@Builder
public class WalletHoldDTO {

    /** 冻结单号。 */
    private final Long holdId;

    /** 冻结后的 Locked SC。 */
    private final String lockedScBalance;
}
