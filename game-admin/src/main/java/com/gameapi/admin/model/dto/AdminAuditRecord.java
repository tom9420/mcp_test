package com.gameapi.admin.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 角色权限保存审计。 */
@Getter
@Builder
public class AdminAuditRecord {

    /** 操作员 ID。 */
    private final long operatorId;

    /** 动作。 */
    private final String action;

    /** 原因。 */
    private final String reason;

    /** 变更前值。 */
    private final String beforeValue;

    /** 变更后值。 */
    private final String afterValue;
}
