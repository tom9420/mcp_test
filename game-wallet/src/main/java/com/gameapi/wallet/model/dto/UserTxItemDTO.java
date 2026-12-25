package com.gameapi.wallet.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 个人中心交易记录一条。Game 与 Redeem 共用，空字段保持 null。 */
@Getter
@Builder
public class UserTxItemDTO {

    /** 记录类型。 */
    private final String type;

    /** 流水 ID，Game 可空。 */
    private final Long ledgerId;

    /** 币种。 */
    private final String currency;

    /** Redeem 动作。 */
    private final String redeemAction;

    /** Redeem 金额。 */
    private final String amount;

    /** 局号。 */
    private final String roundId;

    /** 游戏大类，当前目录无该列。 */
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
