package com.gameapi.wallet.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 释放 Locked SC 成功结果。 */
@Getter
@Builder
public class WalletReleaseDTO {

    /** 释放后可用 SC。 */
    private final String scBalance;

    /** 释放后 Locked SC。 */
    private final String lockedScBalance;
}
