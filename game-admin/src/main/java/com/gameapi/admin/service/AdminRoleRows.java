package com.gameapi.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gameapi.admin.mapper.AdminPermissionMapper;
import com.gameapi.admin.mapper.AdminRoleMapper;
import com.gameapi.admin.mapper.AdminRolePermissionMapper;
import com.gameapi.admin.model.dto.AdminRoleRecord;
import com.gameapi.admin.model.entity.AdminPermissionEntity;
import com.gameapi.admin.model.entity.AdminRoleEntity;
import com.gameapi.admin.model.entity.AdminRolePermissionEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 后台角色行读取。 */
final class AdminRoleRows {

    private final AdminRoleMapper roleMapper;
    private final AdminPermissionMapper permissionMapper;
    private final AdminRolePermissionMapper rolePermissionMapper;

    AdminRoleRows(
            AdminRoleMapper roleMapper,
            AdminPermissionMapper permissionMapper,
            AdminRolePermissionMapper rolePermissionMapper) {
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
        this.rolePermissionMapper = rolePermissionMapper;
    }

    Optional<AdminRoleRecord> findById(long roleId) {
        AdminRoleEntity role = roleMapper.selectOne(new LambdaQueryWrapper<AdminRoleEntity>()
                .eq(AdminRoleEntity::getRoleId, roleId)
                .select(AdminRoleEntity::getRoleId, AdminRoleEntity::getRoleCode, AdminRoleEntity::getStatus));
        if (role == null) {
            return Optional.empty();
        }
        return Optional.of(toRecord(role));
    }

    Optional<AdminRoleRecord> findByCode(String roleCode) {
        AdminRoleEntity role = roleMapper.selectOne(new LambdaQueryWrapper<AdminRoleEntity>()
                .eq(AdminRoleEntity::getRoleCode, roleCode)
                .select(AdminRoleEntity::getRoleId, AdminRoleEntity::getRoleCode, AdminRoleEntity::getStatus));
        if (role == null) {
            return Optional.empty();
        }
        return Optional.of(toRecord(role));
    }

    long permissionIdOf(String code) {
        AdminPermissionEntity permission = permissionMapper.selectOne(new LambdaQueryWrapper<AdminPermissionEntity>()
                .eq(AdminPermissionEntity::getPermissionCode, code)
                .select(AdminPermissionEntity::getPermissionId, AdminPermissionEntity::getPermissionCode));
        return permission.getPermissionId();
    }

    static AdminRolePermissionEntity newRolePermission(long roleId, long permissionId) {
        AdminRolePermissionEntity row = new AdminRolePermissionEntity();
        row.setRoleId(roleId);
        row.setPermissionId(permissionId);
        return row;
    }

    private AdminRoleRecord toRecord(AdminRoleEntity role) {
        return AdminRoleRecord.builder()
                .roleId(role.getRoleId())
                .roleCode(role.getRoleCode())
                .status(role.getStatus())
                .permissionCodes(loadPermissionCodes(role.getRoleId()))
                .build();
    }

    private List<String> loadPermissionCodes(long roleId) {
        List<AdminRolePermissionEntity> rows =
                rolePermissionMapper.selectList(new LambdaQueryWrapper<AdminRolePermissionEntity>()
                        .eq(AdminRolePermissionEntity::getRoleId, roleId)
                        .select(AdminRolePermissionEntity::getRoleId, AdminRolePermissionEntity::getPermissionId));
        List<String> codes = new ArrayList<>();
        for (AdminRolePermissionEntity row : rows) {
            codes.add(permissionCodeOf(row.getPermissionId()));
        }
        return List.copyOf(codes);
    }

    private String permissionCodeOf(long permissionId) {
        AdminPermissionEntity permission = permissionMapper.selectOne(new LambdaQueryWrapper<AdminPermissionEntity>()
                .eq(AdminPermissionEntity::getPermissionId, permissionId)
                .select(AdminPermissionEntity::getPermissionId, AdminPermissionEntity::getPermissionCode));
        if (permission == null) {
            return "";
        }
        return permission.getPermissionCode();
    }
}
