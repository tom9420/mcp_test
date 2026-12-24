package com.gameapi.boot.api.support;

import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.enums.OauthProvider;
import com.gameapi.user.model.dto.DeviceLoginCommandDTO;
import com.gameapi.user.model.dto.OauthAccountCommandDTO;
import com.gameapi.user.model.dto.PasswordLockRecordDTO;
import com.gameapi.user.model.dto.UserRecord;
import com.gameapi.user.service.LoginStore;
import com.gameapi.user.service.PasswordLockMutator;
import com.gameapi.user.service.UserLoginAccountStore;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** 测试用内存登录存储。 */
public final class InMemoryLoginStore implements LoginStore {

    private static final int EXPIRE_MINUTES = 1;

    private final UserLoginAccountStore loginAccountStore;
    private final Map<String, Long> oauthIndex = new ConcurrentHashMap<>();
    private final Map<Long, PasswordLockRecordDTO> locks = new ConcurrentHashMap<>();
    private final Map<String, String> devices = new ConcurrentHashMap<>();

    /**
     * 构造内存登录存储。
     *
     * @param loginAccountStore 登录身份存储
     */
    public InMemoryLoginStore(UserLoginAccountStore loginAccountStore) {
        this.loginAccountStore = loginAccountStore;
    }

    /** 清空绑定、锁定与设备。 */
    public void reset() {
        oauthIndex.clear();
        locks.clear();
        devices.clear();
    }

    /**
     * 把锁定截止时间改到过去，便于测试自动解锁。
     *
     * @param userId 用户 ID
     */
    public void expireLock(long userId) {
        PasswordLockRecordDTO current = locks.get(userId);
        if (current == null) {
            return;
        }
        LocalDateTime expired =
                LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC).minusMinutes(EXPIRE_MINUTES);
        locks.put(
                userId,
                PasswordLockRecordDTO.builder()
                        .userId(userId)
                        .failCount(current.getFailCount())
                        .lockedUntil(expired)
                        .utcDay(current.getUtcDay())
                        .unlockCycleCount(current.getUnlockCycleCount())
                        .build());
    }

    /**
     * 读取当前锁定行。
     *
     * @param userId 用户 ID
     * @return 锁定行
     */
    public PasswordLockRecordDTO lockOf(long userId) {
        return locks.get(userId);
    }

    /**
     * 判断设备是否已写入。
     *
     * @param userId 用户 ID
     * @param deviceId 设备号
     * @return 已写入时返回 true
     */
    public boolean hasDevice(long userId, String deviceId) {
        return devices.containsKey(userId + ":" + deviceId);
    }

    @Override
    public Optional<Long> findUserIdByOauth(OauthProvider provider, String providerUserId) {
        return Optional.ofNullable(oauthIndex.get(oauthKey(provider, providerUserId)));
    }

    /**
     * 列出该用户已绑定的第三方提供方。不返回平台用户 ID。
     *
     * @param userId 用户 ID
     * @return 提供方列表
     */
    @Override
    public List<OauthProvider> listProviders(long userId) {
        List<OauthProvider> providers = new ArrayList<>();
        for (Map.Entry<String, Long> entry : oauthIndex.entrySet()) {
            if (entry.getValue() != null && entry.getValue() == userId) {
                OauthProvider provider = providerOf(entry.getKey());
                if (provider != null) {
                    providers.add(provider);
                }
            }
        }
        return List.copyOf(providers);
    }

    @Override
    public synchronized long createOauthAccount(OauthAccountCommandDTO command) {
        Optional<Long> existing = findUserIdByOauth(command.getProvider(), command.getProviderUserId());
        if (existing.isPresent()) {
            return existing.get();
        }
        UserRecord created = loginAccountStore.createOauthAccount();
        oauthIndex.put(oauthKey(command.getProvider(), command.getProviderUserId()), created.getUserId());
        return created.getUserId();
    }

    @Override
    public synchronized PasswordLockRecordDTO mutatePasswordLock(long userId, PasswordLockMutator mutator) {
        PasswordLockRecordDTO current = locks.get(userId);
        if (current == null) {
            current = PasswordLockRecordDTO.builder()
                    .userId(userId)
                    .failCount(0)
                    .lockedUntil(null)
                    .utcDay(LocalDate.ofInstant(UtcTimes.now(), ZoneOffset.UTC))
                    .unlockCycleCount(0)
                    .build();
        }
        PasswordLockRecordDTO next = mutator.apply(current);
        locks.put(userId, next);
        return next;
    }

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

    @Override
    public void upsertDevice(DeviceLoginCommandDTO command) {
        devices.put(command.getUserId() + ":" + command.getDeviceId(), command.getPlatform());
    }

    private static String oauthKey(OauthProvider provider, String providerUserId) {
        return provider.name() + ":" + providerUserId;
    }

    private static OauthProvider providerOf(String oauthKey) {
        int split = oauthKey.indexOf(':');
        if (split <= 0) {
            return null;
        }
        return OauthProvider.fromRaw(oauthKey.substring(0, split));
    }
}
