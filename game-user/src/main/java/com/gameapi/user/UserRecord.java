package com.gameapi.user;

import lombok.Getter;

/**
 * Stored user account. Password material is never kept on this object.
 */
@Getter
public final class UserRecord {

    private final long userId;
    private final String loginName;
    private final int status;

    public UserRecord(long userId, String loginName, int status) {
        this.userId = userId;
        this.loginName = loginName;
        this.status = status;
    }
}
