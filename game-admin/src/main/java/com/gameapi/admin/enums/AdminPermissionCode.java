package com.gameapi.admin.enums;

/** 本轮后台权限码。 */
public enum AdminPermissionCode {
    /** 已登录后台会话。 */
    ADMIN_SESSION("admin.session"),
    /** 保存角色权限。 */
    PERMISSION_ROLE_SAVE("permission.role.save"),
    /** 发布登录注册配置。 */
    AUTH_CONFIG_SAVE("auth.config.save");

    private final String permissionCode;

    AdminPermissionCode(String permissionCode) {
        this.permissionCode = permissionCode;
    }

    /**
     * 返回落库权限码。
     *
     * @return 权限码
     */
    public String code() {
        return permissionCode;
    }
}
