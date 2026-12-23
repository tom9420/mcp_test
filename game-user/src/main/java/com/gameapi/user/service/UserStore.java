package com.gameapi.user.service;

import com.gameapi.user.model.dto.RegisteredAccountCommandDTO;
import com.gameapi.user.model.dto.UserRecord;
import java.util.Optional;

/** 用户持久化。生产使用用户 MySQL 库。 */
public interface UserStore {

    /**
     * 创建用户。
     *
     * @param loginName 登录名
     * @param passwordHash 密码哈希，可空
     * @return 用户记录
     */
    UserRecord create(String loginName, String passwordHash);

    /**
     * 公开注册创建用户。不写密码凭证。
     *
     * @param command 注册身份
     * @return 用户记录
     */
    UserRecord createRegistered(RegisteredAccountCommandDTO command);

    /**
     * 按 ID 查找用户。
     *
     * @param userId 用户 ID
     * @return 用户记录
     */
    Optional<UserRecord> findById(long userId);

    /**
     * 读取密码哈希。
     *
     * @param userId 用户 ID
     * @return 密码哈希
     */
    Optional<String> findPasswordHash(long userId);
}
