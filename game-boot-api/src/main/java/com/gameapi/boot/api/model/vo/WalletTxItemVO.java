package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** C 端资金历史一条流水。 */
@Getter
@Builder
public class WalletTxItemVO {

    /** 流水 ID。 */
    private final long ledgerId;

    /** 币种。 */
    private final String currency;

    /** 业务类型。 */
    private final String type;

    /** 资金方向。 */
    private final String direction;

    /** 变动金额。 */
    private final String amount;

    /** 变动前可用余额。 */
    private final String balanceBefore;

    /** 变动后可用余额。 */
    private final String balanceAfter;

    /** 状态。 */
    private final String status;

    /** UTC+0 创建时间。 */
    private final String createdAt;

    /** 业务单号。 */
    private final String bizId;
}
