package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 当前卡展示记录，不含密文。 */
@Getter
@Builder
public class BankCardRecordDTO {

    /** 银行卡 ID。 */
    private final long bankCardId;

    /** 用户 ID。 */
    private final long userId;

    /** 持卡人脱敏值。 */
    private final String holderMasked;

    /** 银行名。 */
    private final String bankName;

    /** Routing 末四位。 */
    private final String routingLast4;

    /** 账号末四位。 */
    private final String accountLast4;
}
