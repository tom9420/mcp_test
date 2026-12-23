package com.gameapi.admin.service;

import lombok.Getter;

/** 部署时超管种子账号。 */
@Getter
public final class AdminBootstrapSettings {

    private final String username;
    private final String password;

    /**
     * 构造种子账号。
     *
     * @param username 登录名
     * @param password 明文密码
     */
    public AdminBootstrapSettings(String username, String password) {
        this.username = username;
        this.password = password;
    }
}
