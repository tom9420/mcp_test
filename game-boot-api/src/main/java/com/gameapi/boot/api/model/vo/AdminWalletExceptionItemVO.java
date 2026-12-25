package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 异常账务队列项。 */
@Getter
@Builder
public class AdminWalletExceptionItemVO {

    /** 异常单号。 */
    private final long exceptionId;

    /** 用户 ID。 */
    private final long userId;

    /** 币种。 */
    private final String currency;

    /** 异常类型。 */
    private final String exceptionType;

    /** 状态。 */
    private final int status;

    /** 详情。 */
    private final String detail;
}
