package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 更换申请结果。 */
@Getter
@Builder
public class BankCardReplaceResultDTO {

    /** 申请 ID。 */
    private final String reviewId;

    /** 申请状态。 */
    private final String status;
}
