package com.gameapi.admin.service;

import com.gameapi.admin.model.dto.AdminRoleRecord;
import java.util.List;
import java.util.Optional;

/** 后台角色与权限存储。 */
public interface AdminRoleStore {

    /**
     * 确保七个固定角色与基础权限已存在。
     */
    void ensureCatalog();

    /**
     * 读取操作员当前角色。
     *
     * @param operatorId 操作员 ID
     * @return 角色
     */
    Optional<AdminRoleRecord> findRoleByOperatorId(long operatorId);

    /**
     * 按角色码读取角色。
     *
     * @param roleCode 角色码
     * @return 角色
     */
    Optional<AdminRoleRecord> findRoleByCode(String roleCode);

    /**
     * 覆盖已有角色的权限集合。
     *
     * @param roleId 角色 ID
     * @param permissionCodes 权限码
     */
    void replaceRolePermissions(long roleId, List<String> permissionCodes);

    /**
     * 停用角色。
     *
     * @param roleCode 角色码
     */
    void disableRole(String roleCode);
}
