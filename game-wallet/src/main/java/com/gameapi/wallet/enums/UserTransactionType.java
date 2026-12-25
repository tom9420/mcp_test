package com.gameapi.wallet.enums;

/** 个人中心交易记录类型。 */
public enum UserTransactionType {
    /** 提现冻结与释放。 */
    REDEEM,
    /** 游戏局记录。 */
    GAME,
    /** 人工调账。当前流水无法识别该来源。 */
    MANUAL_ADJUSTMENT,
    /** 商城购买。第一批不展示。 */
    PURCHASE,
    /** 活动奖励。第一批不展示。 */
    ACTIVITY_REWARD;

    /**
     * 判断是否为第一批直接返回空列表的类型。
     *
     * @return 空列表类型时返回 true
     */
    public boolean emptyInBatchOne() {
        return this == PURCHASE || this == ACTIVITY_REWARD || this == MANUAL_ADJUSTMENT;
    }
}
