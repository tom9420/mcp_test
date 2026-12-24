package com.gameapi.boot.api.support;

import com.gameapi.common.enums.AccountStatus;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.user.constant.RegisterLimits;
import com.gameapi.user.enums.RegisterMethod;
import com.gameapi.user.model.dto.RegisteredAccountCommandDTO;
import com.gameapi.user.model.dto.UserRecord;
import com.gameapi.user.service.RegisterFaults;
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
    private final Map<String, Long> phoneIndex = new ConcurrentHashMap<>();
    private final Map<String, Long> emailIndex = new ConcurrentHashMap<>();

    /** 清空内存用户，避免用例互相污染。 */
    public void reset() {
        users.clear();
        hashes.clear();
        loginIndex.clear();
        phoneIndex.clear();
        emailIndex.clear();
    }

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
     * 公开注册创建用户。不写密码凭证。
     *
     * @param command 注册身份
     * @return 用户记录
     */
    @Override
    public UserRecord createRegistered(RegisteredAccountCommandDTO command) {
        if (command.getRegisterMethod() == RegisterMethod.PHONE) {
            String phoneKey = command.getCountryCode() + ":" + command.getPhone();
            Long existing = phoneIndex.putIfAbsent(phoneKey, -1L);
            if (existing != null) {
                throw RegisterFaults.phoneExists();
            }
        } else {
            Long existing = emailIndex.putIfAbsent(command.getEmail(), -1L);
            if (existing != null) {
                throw RegisterFaults.emailExists();
            }
        }
        long userId = ids.incrementAndGet();
        String loginName = RegisterLimits.PUBLIC_LOGIN_PREFIX + userId;
        loginIndex.put(loginName, userId);
        UserRecord record = new UserRecord(userId, loginName, AccountStatus.NORMAL.code());
        users.put(userId, record);
        if (command.getRegisterMethod() == RegisterMethod.PHONE) {
            phoneIndex.put(command.getCountryCode() + ":" + command.getPhone(), userId);
        } else {
            emailIndex.put(command.getEmail(), userId);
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
