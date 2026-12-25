package com.gameapi.boot.api.support;

import com.gameapi.admin.enums.AdminAccountStatus;
import com.gameapi.admin.enums.AdminPermissionCode;
import com.gameapi.admin.enums.AdminRoleCode;
import com.gameapi.admin.model.dto.AdminAuditRecord;
import com.gameapi.admin.model.dto.AdminOperatorRecord;
import com.gameapi.admin.model.dto.AdminRoleRecord;
import com.gameapi.admin.service.AdminAuditStore;
import com.gameapi.admin.service.AdminOperatorStore;
import com.gameapi.admin.service.AdminRoleStore;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** 测试用内存后台存储。 */
public final class InMemoryAdminStore implements AdminOperatorStore, AdminRoleStore, AdminAuditStore {

    private static final long INITIAL_ID = 2000L;

    private final AtomicLong ids = new AtomicLong(INITIAL_ID);
    private final Map<Long, AdminOperatorRecord> operators = new ConcurrentHashMap<>();
    private final Map<String, Long> loginIndex = new ConcurrentHashMap<>();
    private final Map<Long, String> operatorRoles = new ConcurrentHashMap<>();
    private final Map<String, AdminRoleRecord> roles = new ConcurrentHashMap<>();
    private final Map<Long, List<String>> audits = new ConcurrentHashMap<>();

    @Override
    public void ensureCatalog() {
        long roleId = 1L;
        for (AdminRoleCode roleCode : AdminRoleCode.values()) {
            List<String> permissions = new ArrayList<>();
            permissions.add(AdminPermissionCode.ADMIN_SESSION.code());
            if (roleCode == AdminRoleCode.SUPER_ADMIN) {
                permissions.add(AdminPermissionCode.PERMISSION_ROLE_SAVE.code());
                permissions.add(AdminPermissionCode.AUTH_CONFIG_SAVE.code());
                addWalletAll(permissions);
            }
            if (roleCode == AdminRoleCode.OPERATIONS) {
                permissions.add(AdminPermissionCode.AUTH_CONFIG_SAVE.code());
            }
            if (roleCode == AdminRoleCode.FINANCE) {
                addWalletAll(permissions);
            }
            if (roleCode == AdminRoleCode.READONLY_AUDIT) {
                permissions.add(AdminPermissionCode.WALLET_CONFIG_VIEW.code());
                permissions.add(AdminPermissionCode.WALLET_EXCEPTION_VIEW.code());
            }
            addUserPermissions(roleCode, permissions);
            roles.put(
                    roleCode.name(),
                    AdminRoleRecord.builder()
                            .roleId(roleId)
                            .roleCode(roleCode.name())
                            .status(AdminAccountStatus.NORMAL.code())
                            .permissionCodes(List.copyOf(permissions))
                            .build());
            roleId++;
        }
    }

    @Override
    public Optional<AdminOperatorRecord> findByLoginName(String loginName) {
        Long id = loginIndex.get(loginName);
        if (id == null) {
            return Optional.empty();
        }
        return findById(id);
    }

    @Override
    public Optional<AdminOperatorRecord> findById(long operatorId) {
        return Optional.ofNullable(operators.get(operatorId));
    }

    @Override
    public Optional<AdminRoleRecord> findRoleByOperatorId(long operatorId) {
        String roleCode = operatorRoles.get(operatorId);
        if (roleCode == null) {
            return Optional.empty();
        }
        return findRoleByCode(roleCode);
    }

    @Override
    public Optional<AdminRoleRecord> findRoleByCode(String roleCode) {
        return Optional.ofNullable(roles.get(roleCode));
    }

    @Override
    public boolean hasSuperAdmin() {
        return operatorRoles.containsValue(AdminRoleCode.SUPER_ADMIN.name());
    }

    @Override
    public long createOperator(String loginName, String passwordHash, String roleCode) {
        long operatorId = ids.incrementAndGet();
        operators.put(
                operatorId,
                AdminOperatorRecord.builder()
                        .operatorId(operatorId)
                        .loginName(loginName)
                        .passwordHash(passwordHash)
                        .status(AdminAccountStatus.NORMAL.code())
                        .failedCount(0)
                        .tokenVersion(1)
                        .build());
        loginIndex.put(loginName, operatorId);
        operatorRoles.put(operatorId, roleCode);
        return operatorId;
    }

    @Override
    public void recordLoginFailure(long operatorId, int failedCount, LocalDateTime lockedUntil) {
        AdminOperatorRecord current = operators.get(operatorId);
        operators.put(
                operatorId, copy(current, current.getStatus(), failedCount, lockedUntil, current.getTokenVersion()));
    }

    @Override
    public void clearLoginFailure(long operatorId) {
        AdminOperatorRecord current = operators.get(operatorId);
        operators.put(operatorId, copy(current, current.getStatus(), 0, null, current.getTokenVersion()));
    }

    @Override
    public void bumpTokenVersion(long operatorId) {
        AdminOperatorRecord current = operators.get(operatorId);
        operators.put(
                operatorId,
                copy(
                        current,
                        current.getStatus(),
                        current.getFailedCount(),
                        current.getLockedUntil(),
                        current.getTokenVersion() + 1));
    }

    @Override
    public void replaceRolePermissions(long roleId, List<String> permissionCodes) {
        for (Map.Entry<String, AdminRoleRecord> entry : roles.entrySet()) {
            AdminRoleRecord role = entry.getValue();
            if (role.getRoleId() == roleId) {
                roles.put(
                        entry.getKey(),
                        AdminRoleRecord.builder()
                                .roleId(role.getRoleId())
                                .roleCode(role.getRoleCode())
                                .status(role.getStatus())
                                .permissionCodes(List.copyOf(permissionCodes))
                                .build());
            }
        }
    }

    @Override
    public long insertAudit(AdminAuditRecord record) {
        long auditId = ids.incrementAndGet();
        audits.computeIfAbsent(record.getOperatorId(), key -> new ArrayList<>())
                .add(record.getAction()
                        + "|"
                        + record.getReason()
                        + "|"
                        + record.getBeforeValue()
                        + "|"
                        + record.getAfterValue());
        return auditId;
    }

    @Override
    public void disableOperator(long operatorId) {
        AdminOperatorRecord current = operators.get(operatorId);
        operators.put(
                operatorId,
                copy(
                        current,
                        AdminAccountStatus.DISABLED.code(),
                        current.getFailedCount(),
                        current.getLockedUntil(),
                        current.getTokenVersion()));
    }

    @Override
    public void disableRole(String roleCode) {
        AdminRoleRecord role = roles.get(roleCode);
        roles.put(
                roleCode,
                AdminRoleRecord.builder()
                        .roleId(role.getRoleId())
                        .roleCode(role.getRoleCode())
                        .status(AdminAccountStatus.DISABLED.code())
                        .permissionCodes(role.getPermissionCodes())
                        .build());
    }

    /**
     * 返回某操作员的审计条数。
     *
     * @param operatorId 操作员 ID
     * @return 条数
     */
    public int auditCount(long operatorId) {
        List<String> rows = audits.get(operatorId);
        if (rows == null) {
            return 0;
        }
        return rows.size();
    }

    /**
     * 返回某操作员最近一条审计。
     *
     * @param operatorId 操作员 ID
     * @return 审计文本，没有时返回空串
     */
    public String lastAudit(long operatorId) {
        List<String> rows = audits.get(operatorId);
        if (rows == null || rows.isEmpty()) {
            return "";
        }
        return rows.get(rows.size() - 1);
    }

    private static void addWalletAll(List<String> permissions) {
        permissions.add(AdminPermissionCode.WALLET_CONFIG_VIEW.code());
        permissions.add(AdminPermissionCode.WALLET_CONFIG_SAVE.code());
        permissions.add(AdminPermissionCode.WALLET_ADJUST.code());
        permissions.add(AdminPermissionCode.WALLET_EXCEPTION_VIEW.code());
        permissions.add(AdminPermissionCode.WALLET_EXCEPTION_PROCESS.code());
    }

    private static void addUserPermissions(AdminRoleCode roleCode, List<String> permissions) {
        if (roleCode == AdminRoleCode.CHANNEL_OPERATIONS) {
            return;
        }
        permissions.add(AdminPermissionCode.USER_VIEW.code());
        if (roleCode == AdminRoleCode.SUPER_ADMIN
                || roleCode == AdminRoleCode.CUSTOMER_SERVICE
                || roleCode == AdminRoleCode.RISK) {
            permissions.add(AdminPermissionCode.USER_RESTRICT.code());
        }
        if (roleCode == AdminRoleCode.SUPER_ADMIN
                || roleCode == AdminRoleCode.FINANCE
                || roleCode == AdminRoleCode.RISK
                || roleCode == AdminRoleCode.READONLY_AUDIT) {
            permissions.add(AdminPermissionCode.INTERNAL_FREEZE_VIEW.code());
        }
    }

    private static AdminOperatorRecord copy(
            AdminOperatorRecord current, int status, int failedCount, LocalDateTime lockedUntil, int tokenVersion) {
        return AdminOperatorRecord.builder()
                .operatorId(current.getOperatorId())
                .loginName(current.getLoginName())
                .passwordHash(current.getPasswordHash())
                .status(status)
                .failedCount(failedCount)
                .lockedUntil(lockedUntil)
                .tokenVersion(tokenVersion)
                .build();
    }
}
