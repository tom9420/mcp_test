package com.gameapi.wallet.model.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 按用户与幂等键定位幂等单。 */
@Getter
@AllArgsConstructor
public class WalletIdempotentLookup {

    /** 用户 ID。 */
    private final long userId;

    /** 幂等键。 */
    private final String idemKey;
}
