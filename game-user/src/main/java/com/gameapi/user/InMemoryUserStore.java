package com.gameapi.user;

import com.gameapi.common.AccountStatuses;
import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiException;
import com.gameapi.common.ApiMessages;
import com.gameapi.common.HttpStatuses;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Internal seed store for tests and local acceptance without MySQL.
 */
public final class InMemoryUserStore implements UserStore {

    private static final long INITIAL_ID = 1000L;

    private final AtomicLong ids = new AtomicLong(INITIAL_ID);
    private final Map<Long, UserRecord> users = new ConcurrentHashMap<>();
    private final Map<Long, String> hashes = new ConcurrentHashMap<>();
    private final Map<String, Long> loginIndex = new ConcurrentHashMap<>();

    @Override
    public UserRecord create(String loginName, String passwordHash) {
        Long existing = loginIndex.putIfAbsent(loginName, -1L);
        if (existing != null) {
            throw new ApiException(ApiCodes.CONFLICT, ApiMessages.LOGIN_NAME_EXISTS, HttpStatuses.CONFLICT);
        }
        long userId = ids.incrementAndGet();
        UserRecord record = new UserRecord(userId, loginName, AccountStatuses.NORMAL);
        users.put(userId, record);
        loginIndex.put(loginName, userId);
        if (passwordHash != null) {
            hashes.put(userId, passwordHash);
        }
        return record;
    }

    @Override
    public Optional<UserRecord> findById(long userId) {
        return Optional.ofNullable(users.get(userId));
    }

    @Override
    public Optional<String> findPasswordHash(long userId) {
        return Optional.ofNullable(hashes.get(userId));
    }
}
