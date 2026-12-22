package com.gameapi.admin.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 后台角色权限关系行。 */
@Getter
@Setter
@TableName("admin_role_permission")
public class AdminRolePermissionEntity {

    /** 角色 ID。 */
    private Long roleId;

    /** 权限 ID。 */
    private Long permissionId;
}
