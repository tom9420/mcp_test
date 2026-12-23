package com.gameapi.admin.enums;

/** 后台账号与角色状态。 */
public enum AdminAccountStatus {
    /** 正常。 */
    NORMAL(1),
    /** 停用。 */
    DISABLED(2);

    private final int statusCode;

    AdminAccountStatus(int statusCode) {
        this.statusCode = statusCode;
    }

    /**
     * 返回落库状态值。
     *
     * @return 状态值
     */
    public int code() {
        return statusCode;
    }
}
