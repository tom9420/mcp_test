package com.gameapi.admin.service;

import com.gameapi.admin.enums.AdminPermissionCode;
import com.gameapi.admin.model.dto.AdminAuditRecord;
import com.gameapi.admin.model.dto.AdminIdentityDTO;

/** 后台用户接口的权限校验与限制审计。 */
public final class AdminUserAuditService {

    private final AdminAuthService authService;
    private final AdminAuditStore auditStore;

    /**
     * 构造后台用户审计服务。
     *
     * @param authService 认证服务
     * @param auditStore 审计存储
     */
    public AdminUserAuditService(AdminAuthService authService, AdminAuditStore auditStore) {
        this.authService = authService;
        this.auditStore = auditStore;
    }

    /**
     * 要求用户查询权限。
     *
     * @param identity 当前身份
     */
    public void requireView(AdminIdentityDTO identity) {
        authService.requirePermission(identity, AdminPermissionCode.USER_VIEW);
    }

    /**
     * 要求账号限制权限。
     *
     * @param identity 当前身份
     */
    public void requireRestrict(AdminIdentityDTO identity) {
        authService.requirePermission(identity, AdminPermissionCode.USER_RESTRICT);
    }

    /**
     * 要求内部冻结查看权限。
     *
     * @param identity 当前身份
     */
    public void requireFreezeView(AdminIdentityDTO identity) {
        authService.requirePermission(identity, AdminPermissionCode.INTERNAL_FREEZE_VIEW);
    }

    /**
     * 判断是否可看内部冻结金额。
     *
     * @param identity 当前身份
     * @return 有权限时返回 true
     */
    public boolean canViewFreeze(AdminIdentityDTO identity) {
        return identity.getPermissions() != null
                && identity.getPermissions().contains(AdminPermissionCode.INTERNAL_FREEZE_VIEW.code());
    }

    /**
     * 写入限制变更审计。
     *
     * @param identity 当前身份
     * @param reason 原因
     * @param beforeValue 变更前
     * @param afterValue 变更后
     * @return 审计 ID
     */
    public long writeRestrictionAudit(AdminIdentityDTO identity, String reason, String beforeValue, String afterValue) {
        return auditStore.insertAudit(AdminAuditRecord.builder()
                .operatorId(identity.getOperatorId())
                .action(AdminPermissionCode.USER_RESTRICT.code())
                .reason(reason)
                .beforeValue(beforeValue)
                .afterValue(afterValue)
                .build());
    }
}
