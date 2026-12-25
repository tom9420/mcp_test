package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 查询绑定银行卡响应。不含完整账号或 Routing。 */
@Getter
@Builder
public class BankCardQueryVO {

    /** 绑卡状态。 */
    private final String bankBindStatus;

    /** 审核展示状态。 */
    private final String reviewStatus;

    /** 当前卡 ID。 */
    private final String bankCardId;

    /** 脱敏卡信息。 */
    private final MaskedBankVO maskedBank;

    /** 审核中申请 ID。 */
    private final String reviewId;
}
