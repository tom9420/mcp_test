package com.gameapi.wallet.model.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

/** 资金条件更新参数。 */
@Getter
@Builder
public class WalletAccountMutation {

    /** 用户 ID。 */
    private final long userId;

    /** 币种代码。 */
    private final String currency;

    /** 最小单位金额。 */
    private final long amount;

    /** 正常账户状态。 */
    private final int status;

    /** 当前 UTC 时间。 */
    private final LocalDateTime now;
}
