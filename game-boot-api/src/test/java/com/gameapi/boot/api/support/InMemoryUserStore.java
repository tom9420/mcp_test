package com.gameapi.boot.api.support;

import com.gameapi.common.enums.AccountStatus;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.constant.RegisterLimits;
import com.gameapi.user.enums.RegisterMethod;
import com.gameapi.user.model.dto.LoginAccountDTO;
import com.gameapi.user.model.dto.RegisteredAccountCommandDTO;
import com.gameapi.user.model.dto.UserProfileRecordDTO;
import com.gameapi.user.model.dto.UserRecord;
import com.gameapi.user.service.BindFaults;
import com.gameapi.user.service.LoginFaults;
import com.gameapi.user.service.RegisterFaults;
import com.gameapi.user.service.UserLoginAccountStore;
import com.gameapi.user.service.UserProfileQueryStore;
import com.gameapi.user.service.UserStore;
import java.net.HttpURLConnection;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** 测试用内存用户存储。 */
public final class InMemoryUserStore implements UserStore, UserLoginAccountStore, UserProfileQueryStore {

    private static final long INITIAL_ID = 1000L;

    private static final int UNAVAILABLE_STATUS = 2;

    private final AtomicLong ids = new AtomicLong(INITIAL_ID);
    private final Map<Long, UserRecord> users = new ConcurrentHashMap<>();
    private final Map<Long, String> hashes = new ConcurrentHashMap<>();
    private final Map<String, Long> loginIndex = new ConcurrentHashMap<>();
    private final Map<String, Long> phoneIndex = new ConcurrentHashMap<>();
    private final Map<String, Long> emailIndex = new ConcurrentHashMap<>();
    private final Map<Long, LoginAccountDTO> identities = new ConcurrentHashMap<>();
    private final Map<Long, String> registerMethods = new ConcurrentHashMap<>();
    private final Map<Long, LocalDateTime> passwordUpdatedAt = new ConcurrentHashMap<>();
    private final Map<Long, LocalDateTime> createdAt = new ConcurrentHashMap<>();

    /** 清空内存用户，避免用例互相污染。 */
    public void reset() {
        users.clear();
        hashes.clear();
        loginIndex.clear();
        phoneIndex.clear();
        emailIndex.clear();
        identities.clear();
        registerMethods.clear();
        passwordUpdatedAt.clear();
        createdAt.clear();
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
        createdAt.put(userId, utcNow());
        loginIndex.put(loginName, userId);
        identities.put(
                userId,
                LoginAccountDTO.builder()
                        .userId(userId)
                        .status(AccountStatus.NORMAL.code())
                        .registerMethod(RegisterMethod.INTERNAL.name())
                        .build());
        registerMethods.put(userId, RegisterMethod.INTERNAL.name());
        if (passwordHash != null) {
            hashes.put(userId, passwordHash);
            passwordUpdatedAt.put(userId, utcNow());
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
        createdAt.put(userId, utcNow());
        if (command.getRegisterMethod() == RegisterMethod.PHONE) {
            phoneIndex.put(command.getCountryCode() + ":" + command.getPhone(), userId);
            identities.put(
                    userId,
                    LoginAccountDTO.builder()
                            .userId(userId)
                            .status(AccountStatus.NORMAL.code())
                            .countryCode(command.getCountryCode())
                            .phone(command.getPhone())
                            .registerMethod(RegisterMethod.PHONE.name())
                            .build());
            registerMethods.put(userId, RegisterMethod.PHONE.name());
        } else {
            emailIndex.put(command.getEmail(), userId);
            identities.put(
                    userId,
                    LoginAccountDTO.builder()
                            .userId(userId)
                            .status(AccountStatus.NORMAL.code())
                            .email(command.getEmail())
                            .registerMethod(RegisterMethod.EMAIL.name())
                            .build());
            registerMethods.put(userId, RegisterMethod.EMAIL.name());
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

    @Override
    public Optional<LoginAccountDTO> findLoginByPhone(String countryCode, String phone) {
        Long userId = phoneIndex.get(countryCode + ":" + phone);
        if (userId == null || userId < 0) {
            return Optional.empty();
        }
        return findLoginById(userId);
    }

    @Override
    public Optional<LoginAccountDTO> findLoginByEmail(String email) {
        Long userId = emailIndex.get(email);
        if (userId == null || userId < 0) {
            return Optional.empty();
        }
        return findLoginById(userId);
    }

    @Override
    public Optional<LoginAccountDTO> findLoginById(long userId) {
        return Optional.ofNullable(identities.get(userId));
    }

    @Override
    public UserRecord createOauthAccount() {
        long userId = ids.incrementAndGet();
        String loginName = RegisterLimits.PUBLIC_LOGIN_PREFIX + userId;
        loginIndex.put(loginName, userId);
        UserRecord record = new UserRecord(userId, loginName, AccountStatus.NORMAL.code());
        users.put(userId, record);
        createdAt.put(userId, utcNow());
        identities.put(
                userId,
                LoginAccountDTO.builder()
                        .userId(userId)
                        .status(AccountStatus.NORMAL.code())
                        .registerMethod(RegisterMethod.OAUTH.name())
                        .build());
        registerMethods.put(userId, RegisterMethod.OAUTH.name());
        return record;
    }

    @Override
    public void savePasswordHash(long userId, String passwordHash) {
        hashes.put(userId, passwordHash);
        passwordUpdatedAt.put(userId, utcNow());
    }

    /**
     * 按用户 ID 读取资料、身份与是否已设密码。
     *
     * @param userId 用户 ID
     * @return 资料记录
     */
    @Override
    public Optional<UserProfileRecordDTO> findByUserId(long userId) {
        UserRecord user = users.get(userId);
        LoginAccountDTO identity = identities.get(userId);
        if (user == null || identity == null) {
            return Optional.empty();
        }
        boolean passwordSet = hashes.containsKey(userId);
        return Optional.of(UserProfileRecordDTO.builder()
                .userId(userId)
                .registerMethod(registerMethods.getOrDefault(userId, RegisterMethod.INTERNAL.name()))
                .status(user.getStatus())
                .phone(identity.getPhone())
                .email(identity.getEmail())
                .passwordSet(passwordSet)
                .passwordUpdatedAt(passwordSet ? passwordUpdatedAt.get(userId) : null)
                .build());
    }

    private static LocalDateTime utcNow() {
        return LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
    }

    @Override
    public synchronized void bindPhone(long userId, String countryCode, String phone) {
        LoginAccountDTO current = identities.get(userId);
        if (current == null) {
            throw LoginFaults.accountNotFound();
        }
        if (current.getPhone() != null && !current.getPhone().isBlank()) {
            throw BindFaults.alreadyBound();
        }
        String phoneKey = countryCode + ":" + phone;
        Long existing = phoneIndex.putIfAbsent(phoneKey, userId);
        if (existing != null && existing != userId) {
            throw RegisterFaults.phoneExists();
        }
        identities.put(
                userId,
                LoginAccountDTO.builder()
                        .userId(current.getUserId())
                        .status(current.getStatus())
                        .countryCode(countryCode)
                        .phone(phone)
                        .email(current.getEmail())
                        .registerMethod(current.getRegisterMethod())
                        .build());
    }

    /**
     * 将测试账号标为不可用，便于覆盖状态门禁。
     *
     * @param userId 用户 ID
     */
    /**
     * 返回注册时间。
     *
     * @param userId 用户 ID
     * @return 注册时间
     */
    public LocalDateTime createdAt(long userId) {
        return createdAt.get(userId);
    }

    /**
     * 返回全部登录身份，供后台列表测试使用。
     *
     * @return 身份快照
     */
    public Map<Long, LoginAccountDTO> identities() {
        return Map.copyOf(identities);
    }

    /**
     * 返回注册方式。
     *
     * @param userId 用户 ID
     * @return 注册方式
     */
    public String registerMethod(long userId) {
        return registerMethods.get(userId);
    }

    /**
     * 给测试账号写入邮箱，便于后台按邮箱查询。
     *
     * @param userId 用户 ID
     * @param email 小写邮箱
     */
    public void bindEmail(long userId, String email) {
        LoginAccountDTO current = identities.get(userId);
        if (current == null) {
            throw LoginFaults.accountNotFound();
        }
        emailIndex.put(email, userId);
        identities.put(
                userId,
                LoginAccountDTO.builder()
                        .userId(current.getUserId())
                        .status(current.getStatus())
                        .countryCode(current.getCountryCode())
                        .phone(current.getPhone())
                        .email(email)
                        .registerMethod(current.getRegisterMethod())
                        .build());
    }

    /**
     * 将测试账号标为不可用，便于覆盖状态门禁。
     *
     * @param userId 用户 ID
     */
    public void markUnavailable(long userId) {
        LoginAccountDTO current = identities.get(userId);
        if (current == null) {
            return;
        }
        identities.put(
                userId,
                LoginAccountDTO.builder()
                        .userId(current.getUserId())
                        .status(UNAVAILABLE_STATUS)
                        .countryCode(current.getCountryCode())
                        .phone(current.getPhone())
                        .email(current.getEmail())
                        .registerMethod(current.getRegisterMethod())
                        .build());
        UserRecord record = users.get(userId);
        if (record != null) {
            users.put(userId, new UserRecord(record.getUserId(), record.getLoginName(), UNAVAILABLE_STATUS));
        }
    }
}
