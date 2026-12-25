package com.gameapi.admin.service;

import com.gameapi.admin.enums.AdminPermissionCode;
import com.gameapi.admin.enums.AdminRoleCode;
import com.gameapi.admin.model.dto.AdminAuditRecord;
import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.admin.model.dto.AdminRoleRecord;
import com.gameapi.admin.model.dto.AdminRoleSavedDTO;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 保存已有角色的权限。 */
public final class AdminRoleService {

    private final AdminRoleStore roleStore;
    private final AdminAuditStore auditStore;
    private final AdminAuthService authService;

    /**
     * 构造角色服务。
     *
     * @param roleStore 角色存储
     * @param auditStore 审计存储
     * @param authService 认证服务
     */
    public AdminRoleService(AdminRoleStore roleStore, AdminAuditStore auditStore, AdminAuthService authService) {
        this.roleStore = roleStore;
        this.auditStore = auditStore;
        this.authService = authService;
    }

    /**
     * 超管保存已有角色权限，并写审计。
     *
     * @param identity 当前身份
     * @param roleCode 角色码
     * @param permissionCodes 权限码
     * @param reason 原因
     * @return 保存结果
     */
    public AdminRoleSavedDTO savePermissions(
            AdminIdentityDTO identity, String roleCode, List<String> permissionCodes, String reason) {
        authService.requirePermission(identity, AdminPermissionCode.PERMISSION_ROLE_SAVE);
        if (!AdminRoleCode.SUPER_ADMIN.name().equals(identity.getRoleCode())) {
            throw new ApiException(ApiCodes.FORBIDDEN, ApiMessages.FORBIDDEN.text(), HttpURLConnection.HTTP_FORBIDDEN);
        }
        if (reason == null || reason.isBlank()) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.REASON_REQUIRED.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        if (identity.getRoleCode().equals(roleCode)) {
            throw new ApiException(
                    ApiCodes.FORBIDDEN, ApiMessages.ADMIN_SELF_ROLE_FORBIDDEN.text(), HttpURLConnection.HTTP_FORBIDDEN);
        }
        AdminRoleRecord role = roleStore
                .findRoleByCode(roleCode)
                .orElseThrow(() -> new ApiException(
                        ApiCodes.NOT_FOUND, ApiMessages.ADMIN_ROLE_NOT_FOUND.text(), HttpURLConnection.HTTP_NOT_FOUND));
        List<String> normalized = normalizePermissions(permissionCodes);
        String before = String.join(",", role.getPermissionCodes());
        roleStore.replaceRolePermissions(role.getRoleId(), normalized);
        auditStore.insertAudit(AdminAuditRecord.builder()
                .operatorId(identity.getOperatorId())
                .action(AdminPermissionCode.PERMISSION_ROLE_SAVE.code())
                .reason(reason.trim())
                .beforeValue(before)
                .afterValue(String.join(",", normalized))
                .build());
        return AdminRoleSavedDTO.builder().roleId(role.getRoleId()).build();
    }

    private static List<String> normalizePermissions(List<String> permissionCodes) {
        if (permissionCodes == null || permissionCodes.isEmpty()) {
            throw invalidPermission();
        }
        Set<String> allowed = Set.of(
                AdminPermissionCode.ADMIN_SESSION.code(),
                AdminPermissionCode.PERMISSION_ROLE_SAVE.code(),
                AdminPermissionCode.AUTH_CONFIG_SAVE.code(),
                AdminPermissionCode.USER_VIEW.code(),
                AdminPermissionCode.USER_RESTRICT.code(),
                AdminPermissionCode.INTERNAL_FREEZE_VIEW.code());
        Set<String> unique = new LinkedHashSet<>();
        for (String code : permissionCodes) {
            if (code == null || !allowed.contains(code)) {
                throw invalidPermission();
            }
            unique.add(code);
        }
        return new ArrayList<>(unique);
    }

    private static ApiException invalidPermission() {
        return new ApiException(
                ApiCodes.BAD_REQUEST, ApiMessages.ADMIN_PERMISSION_INVALID.text(), HttpURLConnection.HTTP_BAD_REQUEST);
    }
}
