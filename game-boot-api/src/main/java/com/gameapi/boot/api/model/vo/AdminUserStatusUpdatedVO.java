package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 账号限制更新结果。 */
@Getter
@Builder
public class AdminUserStatusUpdatedVO {

    /** 是否成功。 */
    private final boolean success;

    /** 审计 ID。 */
    private final long auditId;
}
