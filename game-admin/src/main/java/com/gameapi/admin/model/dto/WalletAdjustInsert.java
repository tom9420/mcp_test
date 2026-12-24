package com.gameapi.admin.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 新建人工调账单的写入参数。 */
@Getter
@Builder
public class WalletAdjustInsert {

    /** 调账单号。 */
    private final long adjustId;

    /** 用户 ID。 */
    private final long userId;

    /** 币种。 */
    private final String currency;

    /** 动作。 */
    private final String action;

    /** 最小单位金额。 */
    private final long amount;

    /** 原因。 */
    private final String reason;

    /** 操作员 ID。 */
    private final long operatorId;

    /** 解冻目标 hold。 */
    private final Long holdId;

    /** 请求幂等键。 */
    private final String idemKey;

    /** 资金幂等键。 */
    private final String fundsIdemKey;
}
