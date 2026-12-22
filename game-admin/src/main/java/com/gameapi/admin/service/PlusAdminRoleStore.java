package com.gameapi.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.gameapi.admin.enums.AdminAccountStatus;
import com.gameapi.admin.mapper.AdminOperatorRoleMapper;
import com.gameapi.admin.mapper.AdminPermissionMapper;
import com.gameapi.admin.mapper.AdminRoleMapper;
import com.gameapi.admin.mapper.AdminRolePermissionMapper;
import com.gameapi.admin.model.dto.AdminRoleRecord;
import com.gameapi.admin.model.entity.AdminOperatorRoleEntity;
import com.gameapi.admin.model.entity.AdminRoleEntity;
import com.gameapi.admin.model.entity.AdminRolePermissionEntity;
import com.gameapi.common.util.UtcTimes;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.transaction.support.TransactionTemplate;

/** 通过 MyBatis-Plus 持久化后台角色与权限。 */
public final class PlusAdminRoleStore implements AdminRoleStore {

    private final AdminRoleMapper roleMapper;
    private final AdminRolePermissionMapper rolePermissionMapper;
    private final AdminOperatorRoleMapper operatorRoleMapper;
    private final TransactionTemplate transactionTemplate;
    private final AdminCatalogSeed catalogSeed;
    private final AdminRoleRows roleRows;

    /**
     * 构造角色存储。
     *
     * @param roleMapper 角色 Mapper
     * @param permissionMapper 权限 Mapper
     * @param rolePermissionMapper 角色权限 Mapper
     * @param operatorRoleMapper 操作员角色 Mapper
     * @param transactionTemplate 事务模板
     */
    public PlusAdminRoleStore(
            AdminRoleMapper roleMapper,
            AdminPermissionMapper permissionMapper,
            AdminRolePermissionMapper rolePermissionMapper,
            AdminOperatorRoleMapper operatorRoleMapper,
            TransactionTemplate transactionTemplate) {
        this.roleMapper = roleMapper;
        this.rolePermissionMapper = rolePermissionMapper;
        this.operatorRoleMapper = operatorRoleMapper;
        this.transactionTemplate = transactionTemplate;
        this.catalogSeed = new AdminCatalogSeed(roleMapper, permissionMapper, rolePermissionMapper);
        this.roleRows = new AdminRoleRows(roleMapper, permissionMapper, rolePermissionMapper);
    }

    @Override
    public void ensureCatalog() {
        transactionTemplate.executeWithoutResult(
                status -> catalogSeed.ensure(LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC)));
    }

    @Override
    public Optional<AdminRoleRecord> findRoleByOperatorId(long operatorId) {
        AdminOperatorRoleEntity binding = operatorRoleMapper.selectOne(new LambdaQueryWrapper<AdminOperatorRoleEntity>()
                .eq(AdminOperatorRoleEntity::getOperatorId, operatorId)
                .select(AdminOperatorRoleEntity::getOperatorId, AdminOperatorRoleEntity::getRoleId));
        if (binding == null) {
            return Optional.empty();
        }
        return roleRows.findById(binding.getRoleId());
    }

    @Override
    public Optional<AdminRoleRecord> findRoleByCode(String roleCode) {
        return roleRows.findByCode(roleCode);
    }

    @Override
    public void replaceRolePermissions(long roleId, List<String> permissionCodes) {
        transactionTemplate.executeWithoutResult(status -> writeRolePermissions(roleId, permissionCodes));
    }

    @Override
    public void disableRole(String roleCode) {
        roleMapper.update(
                null,
                new LambdaUpdateWrapper<AdminRoleEntity>()
                        .eq(AdminRoleEntity::getRoleCode, roleCode)
                        .set(AdminRoleEntity::getStatus, AdminAccountStatus.DISABLED.code())
                        .set(AdminRoleEntity::getUpdatedAt, LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC)));
    }

    private void writeRolePermissions(long roleId, List<String> permissionCodes) {
        rolePermissionMapper.delete(
                new LambdaQueryWrapper<AdminRolePermissionEntity>().eq(AdminRolePermissionEntity::getRoleId, roleId));
        for (String code : permissionCodes) {
            rolePermissionMapper.insert(AdminRoleRows.newRolePermission(roleId, roleRows.permissionIdOf(code)));
        }
        roleMapper.update(
                null,
                new LambdaUpdateWrapper<AdminRoleEntity>()
                        .eq(AdminRoleEntity::getRoleId, roleId)
                        .set(AdminRoleEntity::getUpdatedAt, LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC)));
    }
}
