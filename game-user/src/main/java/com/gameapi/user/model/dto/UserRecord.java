package com.gameapi.user.model.dto;

import lombok.Getter;

/** 已存储的用户账户。本对象不保存密码材料。 */
@Getter
public final class UserRecord {

    /** 用户 ID。 */
    private final long userId;

    /** 登录名。 */
    private final String loginName;

    /** 账户状态。 */
    private final int status;

    /**
     * 构造用户记录。
     *
     * @param userId 用户 ID
     * @param loginName 登录名
     * @param status 账户状态
     */
    public UserRecord(long userId, String loginName, int status) {
        this.userId = userId;
        this.loginName = loginName;
        this.status = status;
    }
}
