package com.gameapi.admin.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 人工调账单记录。 */
@Getter
@Builder
public class WalletAdjustRecord {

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

    /** 状态。 */
    private final int status;

    /** 操作员 ID。 */
    private final long operatorId;

    /** 冻结或解冻目标 hold。 */
    private final Long holdId;

    /** 流水 ID。 */
    private final Long ledgerId;

    /** 请求幂等键。 */
    private final String idemKey;

    /** 资金幂等键。 */
    private final String fundsIdemKey;
}
