package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 首次绑定命令。账号字段不得进入日志。 */
@Getter
@Builder
public class BankCardBindCommandDTO {

    /** 当前用户 ID。 */
    private final long userId;

    /** 持卡人。 */
    private final String holder;

    /** 银行名。 */
    private final String bankName;

    /** 9 位 ABA Routing 号码。 */
    private final String routingNumber;

    /** 账号。 */
    private final String accountNumber;
}
