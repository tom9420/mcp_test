package com.gameapi.wallet.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 个人中心可见的可用余额。不含锁定 SC。 */
@Getter
@Builder
public class WalletAvailableBalanceDTO {

    /** GC 可用余额。 */
    private final String gcBalance;

    /** SC 可用余额。 */
    private final String scBalance;
}
