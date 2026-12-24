package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 人工调账响应。 */
@Getter
@Builder
public class AdminWalletAdjustVO {

    /** 调账单号。 */
    private final long adjustId;

    /** 状态。 */
    private final String status;

    /** 冻结成功后的 hold 单号。 */
    private final Long holdId;
}
