package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 审核中更换申请记录。 */
@Getter
@Builder
public class BankCardReplaceRecordDTO {

    /** 申请 ID。 */
    private final long replaceId;

    /** 用户 ID。 */
    private final long userId;

    /** 当前卡 ID。 */
    private final long bankCardId;

    /** 申请状态。 */
    private final String status;
}
