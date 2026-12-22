package com.gameapi.admin.model.dto;

import com.gameapi.admin.enums.AdminAccountStatus;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 后台角色内部记录。 */
@Getter
@Builder
public class AdminRoleRecord {

    /** 角色 ID。 */
    private final long roleId;

    /** 角色码。 */
    private final String roleCode;

    /** 角色状态。 */
    private final int status;

    /** 当前权限码。 */
    private final List<String> permissionCodes;

    /**
     * 判断角色是否停用。
     *
     * @return 停用时返回 true
     */
    public boolean disabled() {
        return status != AdminAccountStatus.NORMAL.code();
    }

    /**
     * 判断当前权限是否包含指定权限码。
     *
     * @param permissionCode 权限码
     * @return 包含时返回 true
     */
    public boolean hasPermission(String permissionCode) {
        return permissionCodes != null && permissionCodes.contains(permissionCode);
    }
}
