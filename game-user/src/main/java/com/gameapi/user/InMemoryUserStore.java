package com.gameapi.user;

import com.gameapi.common.AccountStatus;
import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiException;
import com.gameapi.common.ApiMessages;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.http.HttpStatus;

/** 无 MySQL 时供测试与本地验收使用的内存用户存储。 */
public final class InMemoryUserStore implements UserStore {

    /** INITIAL_ID。 */
    private static final long INITIAL_ID = 1000L;

    /** 用户 ID 序列。 */
    private final AtomicLong ids = new AtomicLong(INITIAL_ID);

    /** 用户记录。 */
    private final Map<Long, UserRecord> users = new ConcurrentHashMap<>();

    /** 密码哈希。 */
    private final Map<Long, String> hashes = new ConcurrentHashMap<>();

    /** 登录名索引。 */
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
            throw new ApiException(ApiCodes.CONFLICT, ApiMessages.LOGIN_NAME_EXISTS.text(), HttpStatus.CONFLICT);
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
