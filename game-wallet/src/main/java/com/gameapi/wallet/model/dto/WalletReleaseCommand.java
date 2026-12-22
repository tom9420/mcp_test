package com.gameapi.wallet.model.dto;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

/** 释放 Locked SC 命令。 */
@Getter
@Builder
public class WalletReleaseCommand {

    /** 用户 ID，用于分片路由。 */
    private final long userId;

    /** 冻结单号。 */
    private final long holdId;

    /** 释放金额。 */
    private final BigDecimal amount;

    /** 释放原因。 */
    private final String reason;

    /** 幂等键。 */
    private final String idempotencyKey;
}
