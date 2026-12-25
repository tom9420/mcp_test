package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 更换申请落库材料。 */
@Getter
@Builder
public class BankCardReplaceInsertDTO {

    /** 申请 ID。 */
    private final long replaceId;

    /** 用户 ID。 */
    private final long userId;

    /** 当前卡 ID。 */
    private final long bankCardId;

    /** 更换原因。 */
    private final String reason;
}
