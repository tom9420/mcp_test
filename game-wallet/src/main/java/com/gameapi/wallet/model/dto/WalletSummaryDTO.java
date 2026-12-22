package com.gameapi.wallet.model.dto;

import com.gameapi.common.enums.WalletCurrency;
import lombok.Builder;
import lombok.Getter;

/** 钱包摘要传输对象。金额已格式化为展示字符串。 */
@Getter
@Builder
public class WalletSummaryDTO {

    /** GC 可用余额。 */
    private final String gcBalance;

    /** SC 可用余额。 */
    private final String scBalance;

    /** 锁定 SC 余额。 */
    private final String lockedScBalance;

    /** 当前展示币种。 */
    private final WalletCurrency currentCurrency;

    /** KYC 展示状态。 */
    private final String kycStatus;
}
