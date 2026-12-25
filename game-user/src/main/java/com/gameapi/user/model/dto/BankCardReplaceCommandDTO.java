package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 更换申请命令。 */
@Getter
@Builder
public class BankCardReplaceCommandDTO {

    /** 当前用户 ID。 */
    private final long userId;

    /** 当前卡 ID。 */
    private final String bankCardId;

    /** 更换原因。 */
    private final String reason;
}
