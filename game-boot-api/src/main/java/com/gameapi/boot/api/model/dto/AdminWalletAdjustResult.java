package com.gameapi.boot.api.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 后台调账编排结果。 */
@Getter
@Builder
public class AdminWalletAdjustResult {

    /** 调账单号。 */
    private final long adjustId;

    /** 状态。 */
    private final String status;

    /** 冻结单号。 */
    private final Long holdId;
}
