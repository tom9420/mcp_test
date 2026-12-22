package com.gameapi.wallet.model.dto;

import lombok.Getter;
import lombok.Setter;

/** 钱包摘要联表投影，不是对外接口视图。 */
@Getter
@Setter
public class WalletSummaryRow {

    /** GC 可用余额。 */
    private Long gcAvailable;

    /** SC 可用余额。 */
    private Long scAvailable;

    /** 锁定 SC。 */
    private Long lockedSc;

    /** 当前展示币种代码。 */
    private String currentCurrency;
}
