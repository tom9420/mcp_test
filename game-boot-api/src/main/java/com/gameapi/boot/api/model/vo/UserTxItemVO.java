package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 个人中心交易记录一条。 */
@Getter
@Builder
public class UserTxItemVO {

    /** 记录类型。 */
    private final String type;

    /** 流水 ID。 */
    private final Long ledgerId;

    /** 币种。 */
    private final String currency;

    /** Redeem 动作。 */
    private final String redeemAction;

    /** Redeem 金额。 */
    private final String amount;

    /** 局号。 */
    private final String roundId;

    /** 游戏大类。 */
    private final String gameCategory;

    /** 游戏名。 */
    private final String gameName;

    /** 下注金额。 */
    private final String betAmount;

    /** 中奖金额。 */
    private final String winAmount;

    /** 变动前可用余额。 */
    private final String balanceBefore;

    /** 变动后可用余额。 */
    private final String balanceAfter;

    /** 状态。 */
    private final String status;

    /** UTC+0 时间。 */
    private final String createdAt;

    /** 业务单号。 */
    private final String bizId;
}
