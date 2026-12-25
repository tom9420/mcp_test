package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 后台详情中的有效限制。 */
@Getter
@Builder
public class AdminUserRestrictionViewDTO {

    /** 限制类型。 */
    private final String restrictionType;

    /** 原因。 */
    private final String reason;

    /** 到期时间 UTC+0。 */
    private final String expireAt;

    /** 备注，可空。 */
    private final String remark;
}
