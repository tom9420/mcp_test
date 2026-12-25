package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 首次绑定落库材料。密文不得进入日志。 */
@Getter
@Builder
public class BankCardInsertDTO {

    /** 银行卡 ID。 */
    private final long bankCardId;

    /** 用户 ID。 */
    private final long userId;

    /** 持卡人密文。 */
    private final String holderCipher;

    /** 持卡人脱敏值。 */
    private final String holderMasked;

    /** 银行名。 */
    private final String bankName;

    /** Routing 密文。 */
    private final String routingCipher;

    /** Routing 末四位。 */
    private final String routingLast4;

    /** 账号密文。 */
    private final String accountCipher;

    /** 账号末四位。 */
    private final String accountLast4;
}
