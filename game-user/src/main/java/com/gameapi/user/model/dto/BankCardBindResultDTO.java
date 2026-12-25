package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 首次绑定结果。 */
@Getter
@Builder
public class BankCardBindResultDTO {

    /** 新卡 ID。 */
    private final String bankCardId;

    /** 绑定状态。 */
    private final String status;
}
