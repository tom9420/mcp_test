package com.gameapi.user.service;

import com.gameapi.user.enums.OauthProvider;
import com.gameapi.user.model.dto.DeviceLoginCommandDTO;
import com.gameapi.user.model.dto.OauthAccountCommandDTO;
import com.gameapi.user.model.dto.PasswordLockRecordDTO;
import java.util.List;
import java.util.Optional;

/** 登录绑定、密码锁定与设备写入。生产使用用户 MySQL 库。 */
public interface LoginStore {

    /**
     * 按提供方与平台用户 ID 查找已绑定用户。
     *
     * @param provider 提供方
     * @param providerUserId 平台用户 ID
     * @return 用户 ID
     */
    Optional<Long> findUserIdByOauth(OauthProvider provider, String providerUserId);

    /**
     * 列出该用户已绑定的第三方提供方。不返回平台用户 ID。
     *
     * @param userId 用户 ID
     * @return 提供方列表
     */
    List<OauthProvider> listProviders(long userId);

    /**
     * 第三方首次登录：同一事务创建账号并写入绑定。并发冲突后回读已有绑定。
     *
     * @param command 创建命令
     * @return 用户 ID
     */
    long createOauthAccount(OauthAccountCommandDTO command);

    /**
     * 在用户行锁内读取并改写密码锁定状态。
     *
     * @param userId 用户 ID
     * @param mutator 锁定状态变更
     * @return 变更后的锁定行
     */
    PasswordLockRecordDTO mutatePasswordLock(long userId, PasswordLockMutator mutator);

    /**
     * 清零失败计数与锁定，供后续找回密码调用。
     *
     * @param userId 用户 ID
     */
    void clearPasswordLock(long userId);

    /**
     * 按用户与设备号写入或更新最近登录。
     *
     * @param command 设备命令
     */
    void upsertDevice(DeviceLoginCommandDTO command);
}
