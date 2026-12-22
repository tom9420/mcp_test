package com.gameapi.wallet.model.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 按用户与币种定位账户。 */
@Getter
@AllArgsConstructor
public class WalletAccountKey {

    /** 用户 ID。 */
    private final long userId;

    /** 币种代码。 */
    private final String currency;
}
