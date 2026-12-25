package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 银行卡脱敏展示。 */
@Getter
@Builder
public class MaskedBankDTO {

    /** 持卡人脱敏值。 */
    private final String holderMasked;

    /** 银行名。 */
    private final String bankName;

    /** Routing 脱敏值。 */
    private final String routingMasked;

    /** 账号脱敏值。 */
    private final String accountMasked;
}
