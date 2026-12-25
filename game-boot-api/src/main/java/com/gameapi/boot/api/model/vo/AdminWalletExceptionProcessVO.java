package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 异常账务处理响应。 */
@Getter
@Builder
public class AdminWalletExceptionProcessVO {

    /** 处理状态。 */
    private final String processStatus;

    /** 异常单号。 */
    private final long exceptionId;

    /** 处理动作。 */
    private final String action;
}
