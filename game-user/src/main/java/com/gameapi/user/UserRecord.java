package com.gameapi.user;

/**
 * Stored user account. Password material is never kept on this object.
 */
public final class UserRecord {

    private final long userId;
    private final String loginName;
    private final int status;

    public UserRecord(long userId, String loginName, int status) {
        this.userId = userId;
        this.loginName = loginName;
        this.status = status;
    }

    public long getUserId() {
        return userId;
    }

    public String getLoginName() {
        return loginName;
    }

    public int getStatus() {
        return status;
    }
}
