package com.gameapi.user.model.dto;

import com.gameapi.user.enums.BankBindStatus;
import com.gameapi.user.enums.BankReviewStatus;
import lombok.Builder;
import lombok.Getter;

/** 当前用户绑卡查询结果。 */
@Getter
@Builder
public class BankCardViewDTO {

    /** 绑卡状态。 */
    private final BankBindStatus bankBindStatus;

    /** 审核展示状态。 */
    private final BankReviewStatus reviewStatus;

    /** 当前卡 ID，未绑卡时为空。 */
    private final String bankCardId;

    /** 脱敏卡信息，未绑卡时为空。 */
    private final MaskedBankDTO maskedBank;

    /** 审核中申请 ID，无申请时为空。 */
    private final String reviewId;
}
