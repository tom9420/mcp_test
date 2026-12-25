package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 首次绑定银行卡响应。 */
@Getter
@Builder
public class BankCardBindVO {

    /** 银行卡 ID。 */
    private final String bankCardId;

    /** 绑定状态。 */
    private final String status;
}
