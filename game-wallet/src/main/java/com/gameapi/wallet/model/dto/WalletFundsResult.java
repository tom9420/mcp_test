package com.gameapi.wallet.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 内部资金动作成功结果。金额保持最小单位。 */
@Getter
@Builder
public class WalletFundsResult {

    /** 流水 ID，零元成功时为空。 */
    private final Long ledgerId;

    /** 变动后可用余额。 */
    private final long availableAfter;

    /** 变动后锁定 SC。 */
    private final long lockedScAfter;

    /** hold 成功时的冻结单号。 */
    private final Long holdId;
}
