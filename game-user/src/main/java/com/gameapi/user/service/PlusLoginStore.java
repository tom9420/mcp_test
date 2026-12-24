package com.gameapi.user.service;

import com.gameapi.user.enums.OauthProvider;
import com.gameapi.user.login.mapper.UserDeviceMapper;
import com.gameapi.user.login.mapper.UserOauthBindingMapper;
import com.gameapi.user.login.mapper.UserPasswordLockMapper;
import com.gameapi.user.model.dto.DeviceLoginCommandDTO;
import com.gameapi.user.model.dto.OauthAccountCommandDTO;
import com.gameapi.user.model.dto.PasswordLockRecordDTO;
import java.util.List;
import java.util.Optional;
import org.springframework.transaction.support.TransactionTemplate;

/** 通过 MyBatis-Plus 持久化登录绑定、锁定与设备。 */
public final class PlusLoginStore implements LoginStore {

    private final PlusOauthBindingAccess oauthAccess;
    private final PlusPasswordLockAccess lockAccess;
    private final PlusDeviceLoginAccess deviceAccess;

    /**
     * 构造登录存储。
     *
     * @param oauthMapper 绑定 Mapper
     * @param lockMapper 锁定 Mapper
     * @param deviceMapper 设备 Mapper
     * @param transactionTemplate 事务模板
     * @param loginAccountStore 登录身份存储
     */
    public PlusLoginStore(
            UserOauthBindingMapper oauthMapper,
            UserPasswordLockMapper lockMapper,
            UserDeviceMapper deviceMapper,
            TransactionTemplate transactionTemplate,
            UserLoginAccountStore loginAccountStore) {
        this.oauthAccess = new PlusOauthBindingAccess(oauthMapper, transactionTemplate, loginAccountStore);
        this.lockAccess = new PlusPasswordLockAccess(lockMapper, transactionTemplate);
        this.deviceAccess = new PlusDeviceLoginAccess(deviceMapper, transactionTemplate);
    }

    /**
     * 按提供方与平台用户 ID 查找已绑定用户。
     *
     * @param provider 提供方
     * @param providerUserId 平台用户 ID
     * @return 用户 ID
     */
    @Override
    public Optional<Long> findUserIdByOauth(OauthProvider provider, String providerUserId) {
        return oauthAccess.findUserId(provider, providerUserId);
    }

    /**
     * 列出该用户已绑定的第三方提供方。不返回平台用户 ID。
     *
     * @param userId 用户 ID
     * @return 提供方列表
     */
    @Override
    public List<OauthProvider> listProviders(long userId) {
        return oauthAccess.listProviders(userId);
    }

    /**
     * 第三方首次登录：同一事务创建账号并写入绑定。并发冲突后回读已有绑定。
     *
     * @param command 创建命令
     * @return 用户 ID
     */
    @Override
    public long createOauthAccount(OauthAccountCommandDTO command) {
        return oauthAccess.createAccount(command);
    }

    /**
     * 在用户行锁内读取并改写密码锁定状态。
     *
     * @param userId 用户 ID
     * @param mutator 锁定状态变更
     * @return 变更后的锁定行
     */
    @Override
    public PasswordLockRecordDTO mutatePasswordLock(long userId, PasswordLockMutator mutator) {
        return lockAccess.mutate(userId, mutator);
    }

    /**
     * 清零失败计数与锁定，供后续找回密码调用。
     *
     * @param userId 用户 ID
     */
    @Override
    public void clearPasswordLock(long userId) {
        mutatePasswordLock(userId, current -> PasswordLockRecordDTO.builder()
                .userId(userId)
                .failCount(0)
                .lockedUntil(null)
                .utcDay(current.getUtcDay())
                .unlockCycleCount(0)
                .build());
    }

    /**
     * 按用户与设备号写入或更新最近登录。
     *
     * @param command 设备命令
     */
    @Override
    public void upsertDevice(DeviceLoginCommandDTO command) {
        deviceAccess.upsert(command);
    }
}
