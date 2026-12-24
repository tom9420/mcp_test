package com.gameapi.wallet.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 汇总某 hold 已成功释放金额的查询条件。 */
@Getter
@Builder
public class WalletReleaseSumQuery {

    /** 用户 ID。 */
    private final long userId;

    /** hold 单号文本。 */
    private final String holdId;

    /** 释放方向。 */
    private final int direction;

    /** 成功状态。 */
    private final int status;

    /** 释放业务类型，用于隔离 Redeem 与人工解冻。 */
    private final String bizType;
}
