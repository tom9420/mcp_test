package com.gameapi.admin.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 异常处理记录。 */
@Getter
@Builder
public class WalletExceptionActionRecord {

    /** 处理记录号。 */
    private final long actionId;

    /** 异常单号。 */
    private final long exceptionId;

    /** 处理动作。 */
    private final String action;

    /** 原因。 */
    private final String reason;

    /** 处理状态。 */
    private final String processStatus;
}
