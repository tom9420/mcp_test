package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 更换申请响应。 */
@Getter
@Builder
public class BankCardReplaceVO {

    /** 申请 ID。 */
    private final String reviewId;

    /** 申请状态。 */
    private final String status;
}
