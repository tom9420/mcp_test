package com.gameapi.boot.api.web;

import com.gameapi.common.WalletCurrency;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** 切换展示币种请求。 */
@Getter
@Setter
public class SwitchCurrencyRequest {

    /** 目标币种。 */
    @NotNull
    private WalletCurrency currency;
}
