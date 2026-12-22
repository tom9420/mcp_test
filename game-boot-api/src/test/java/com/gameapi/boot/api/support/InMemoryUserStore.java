package com.gameapi.boot.api.support;

import com.gameapi.common.enums.AccountStatus;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.user.model.dto.UserRecord;
import com.gameapi.user.service.UserStore;
import java.net.HttpURLConnection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** 测试用内存用户存储。 */
public final class InMemoryUserStore implements UserStore {

    private static final long INITIAL_ID = 1000L;

    private final AtomicLong ids = new AtomicLong(INITIAL_ID);
    private final Map<Long, UserRecord> users = new ConcurrentHashMap<>();
    private final Map<Long, String> hashes = new ConcurrentHashMap<>();
    private final Map<String, Long> loginIndex = new ConcurrentHashMap<>();

    /**
     * 创建用户。
     *
     * @param loginName 登录名
     * @param passwordHash 密码哈希，可空
     * @return 用户记录
     */
    @Override
    public UserRecord create(String loginName, String passwordHash) {
        Long existing = loginIndex.putIfAbsent(loginName, -1L);
        if (existing != null) {
            throw new ApiException(
                    ApiCodes.CONFLICT, ApiMessages.LOGIN_NAME_EXISTS.text(), HttpURLConnection.HTTP_CONFLICT);
        }
        long userId = ids.incrementAndGet();
        UserRecord record = new UserRecord(userId, loginName, AccountStatus.NORMAL.code());
        users.put(userId, record);
        loginIndex.put(loginName, userId);
        if (passwordHash != null) {
            hashes.put(userId, passwordHash);
        }
        return record;
    }

    /**
     * 按 ID 查找用户。
     *
     * @param userId 用户 ID
     * @return 用户记录
     */
    @Override
    public Optional<UserRecord> findById(long userId) {
        return Optional.ofNullable(users.get(userId));
    }

    /**
     * 读取密码哈希。
     *
     * @param userId 用户 ID
     * @return 密码哈希
     */
    @Override
    public Optional<String> findPasswordHash(long userId) {
        return Optional.ofNullable(hashes.get(userId));
    }
}
