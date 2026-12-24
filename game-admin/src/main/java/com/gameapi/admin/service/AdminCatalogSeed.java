package com.gameapi.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gameapi.admin.enums.AdminAccountStatus;
import com.gameapi.admin.enums.AdminPermissionCode;
import com.gameapi.admin.enums.AdminRoleCode;
import com.gameapi.admin.mapper.AdminPermissionMapper;
import com.gameapi.admin.mapper.AdminRoleMapper;
import com.gameapi.admin.mapper.AdminRolePermissionMapper;
import com.gameapi.admin.model.entity.AdminPermissionEntity;
import com.gameapi.admin.model.entity.AdminRoleEntity;
import com.gameapi.admin.model.entity.AdminRolePermissionEntity;
import java.time.LocalDateTime;

/** 启动时补齐固定角色与权限目录。 */
final class AdminCatalogSeed {

    private static final long SUPER_ADMIN_ROLE_ID = 1L;

    private static final long SESSION_PERMISSION_ID = 1L;

    private static final long ROLE_SAVE_PERMISSION_ID = 1L + 1L;

    private static final long AUTH_CONFIG_SAVE_PERMISSION_ID = ROLE_SAVE_PERMISSION_ID + 1L;

    private static final long USER_VIEW_PERMISSION_ID = AUTH_CONFIG_SAVE_PERMISSION_ID + 1L;

    private static final long USER_RESTRICT_PERMISSION_ID = USER_VIEW_PERMISSION_ID + 1L;

    private static final long INTERNAL_FREEZE_PERMISSION_ID = USER_RESTRICT_PERMISSION_ID + 1L;

    private static final long OPERATIONS_ROLE_ID = 1L + 1L;

    private static final long CUSTOMER_SERVICE_ROLE_ID = OPERATIONS_ROLE_ID + 1L;

    private static final long FINANCE_ROLE_ID = CUSTOMER_SERVICE_ROLE_ID + 1L;

    private static final long RISK_ROLE_ID = FINANCE_ROLE_ID + 1L;

    private static final long READONLY_AUDIT_ROLE_ID = RISK_ROLE_ID + 1L + 1L;

    private final AdminRoleMapper roleMapper;
    private final AdminPermissionMapper permissionMapper;
    private final AdminRolePermissionMapper rolePermissionMapper;

    AdminCatalogSeed(
            AdminRoleMapper roleMapper,
            AdminPermissionMapper permissionMapper,
            AdminRolePermissionMapper rolePermissionMapper) {
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
        this.rolePermissionMapper = rolePermissionMapper;
    }

    void ensure(LocalDateTime now) {
        long roleId = 1L;
        for (AdminRoleCode roleCode : AdminRoleCode.values()) {
            insertRoleIfMissing(roleId, roleCode, now);
            roleId++;
        }
        ensurePermission(SESSION_PERMISSION_ID, AdminPermissionCode.ADMIN_SESSION.code(), now);
        ensurePermission(ROLE_SAVE_PERMISSION_ID, AdminPermissionCode.PERMISSION_ROLE_SAVE.code(), now);
        ensurePermission(AUTH_CONFIG_SAVE_PERMISSION_ID, AdminPermissionCode.AUTH_CONFIG_SAVE.code(), now);
        ensurePermission(USER_VIEW_PERMISSION_ID, AdminPermissionCode.USER_VIEW.code(), now);
        ensurePermission(USER_RESTRICT_PERMISSION_ID, AdminPermissionCode.USER_RESTRICT.code(), now);
        ensurePermission(INTERNAL_FREEZE_PERMISSION_ID, AdminPermissionCode.INTERNAL_FREEZE_VIEW.code(), now);
        ensureRolePermission(SUPER_ADMIN_ROLE_ID, SESSION_PERMISSION_ID);
        ensureRolePermission(SUPER_ADMIN_ROLE_ID, ROLE_SAVE_PERMISSION_ID);
        ensureRolePermission(SUPER_ADMIN_ROLE_ID, AUTH_CONFIG_SAVE_PERMISSION_ID);
        ensureRolePermission(OPERATIONS_ROLE_ID, AUTH_CONFIG_SAVE_PERMISSION_ID);
        grantUserPermissions();
        for (long id = ROLE_SAVE_PERMISSION_ID; id <= AdminRoleCode.values().length; id++) {
            ensureRolePermission(id, SESSION_PERMISSION_ID);
        }
    }

    private void grantUserPermissions() {
        grantView(SUPER_ADMIN_ROLE_ID);
        grantRestrict(SUPER_ADMIN_ROLE_ID);
        grantFreeze(SUPER_ADMIN_ROLE_ID);
        grantView(OPERATIONS_ROLE_ID);
        grantView(CUSTOMER_SERVICE_ROLE_ID);
        grantRestrict(CUSTOMER_SERVICE_ROLE_ID);
        grantView(FINANCE_ROLE_ID);
        grantFreeze(FINANCE_ROLE_ID);
        grantView(RISK_ROLE_ID);
        grantRestrict(RISK_ROLE_ID);
        grantFreeze(RISK_ROLE_ID);
        grantView(READONLY_AUDIT_ROLE_ID);
        grantFreeze(READONLY_AUDIT_ROLE_ID);
    }

    private void grantView(long roleId) {
        ensureRolePermission(roleId, USER_VIEW_PERMISSION_ID);
    }

    private void grantRestrict(long roleId) {
        ensureRolePermission(roleId, USER_RESTRICT_PERMISSION_ID);
    }

    private void grantFreeze(long roleId) {
        ensureRolePermission(roleId, INTERNAL_FREEZE_PERMISSION_ID);
    }

    private void insertRoleIfMissing(long roleId, AdminRoleCode roleCode, LocalDateTime now) {
        if (roleMapper.selectById(roleId) != null) {
            return;
        }
        AdminRoleEntity role = new AdminRoleEntity();
        role.setRoleId(roleId);
        role.setRoleCode(roleCode.name());
        role.setRoleName(roleCode.name());
        role.setStatus(AdminAccountStatus.NORMAL.code());
        role.setCreatedAt(now);
        role.setUpdatedAt(now);
        roleMapper.insert(role);
    }

    private void ensurePermission(long permissionId, String code, LocalDateTime now) {
        if (permissionMapper.selectById(permissionId) != null) {
            return;
        }
        AdminPermissionEntity permission = new AdminPermissionEntity();
        permission.setPermissionId(permissionId);
        permission.setPermissionCode(code);
        permission.setCreatedAt(now);
        permissionMapper.insert(permission);
    }

    private void ensureRolePermission(long roleId, long permissionId) {
        Long count = rolePermissionMapper.selectCount(new LambdaQueryWrapper<AdminRolePermissionEntity>()
                .eq(AdminRolePermissionEntity::getRoleId, roleId)
                .eq(AdminRolePermissionEntity::getPermissionId, permissionId));
        if (count != null && count > 0L) {
            return;
        }
        rolePermissionMapper.insert(AdminRoleRows.newRolePermission(roleId, permissionId));
    }
}
