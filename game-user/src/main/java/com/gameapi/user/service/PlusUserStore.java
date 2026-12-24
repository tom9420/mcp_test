package com.gameapi.user.service;

import com.gameapi.common.enums.AccountStatus;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.constant.RegisterLimits;
import com.gameapi.user.enums.RegisterMethod;
import com.gameapi.user.mapper.UserAccountMapper;
import com.gameapi.user.mapper.UserCredentialMapper;
import com.gameapi.user.mapper.UserProfileMapper;
import com.gameapi.user.model.dto.RegisteredAccountCommandDTO;
import com.gameapi.user.model.dto.UserRecord;
import com.gameapi.user.model.entity.UserAccountEntity;
import com.gameapi.user.model.entity.UserCredentialEntity;
import com.gameapi.user.model.entity.UserProfileEntity;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.support.TransactionTemplate;

/** 通过 MyBatis-Plus 持久化用户。注册只写用户库。 */
public final class PlusUserStore implements UserStore {

    /** 账户 Mapper。 */
    private final UserAccountMapper accountMapper;

    /** 资料 Mapper。 */
    private final UserProfileMapper profileMapper;

    /** 凭证 Mapper。 */
    private final UserCredentialMapper credentialMapper;

    /** 用户库事务模板。 */
    private final TransactionTemplate transactionTemplate;

    /** 雪花 ID 生成器。 */
    private final SnowflakeIdGenerator idGenerator;

    /**
     * 构造用户存储。
     *
     * @param accountMapper 账户 Mapper
     * @param profileMapper 资料 Mapper
     * @param credentialMapper 凭证 Mapper
     * @param transactionTemplate 事务模板
     * @param idGenerator ID 生成器
     */
    public PlusUserStore(
            UserAccountMapper accountMapper,
            UserProfileMapper profileMapper,
            UserCredentialMapper credentialMapper,
            TransactionTemplate transactionTemplate,
            SnowflakeIdGenerator idGenerator) {
        this.accountMapper = accountMapper;
        this.profileMapper = profileMapper;
        this.credentialMapper = credentialMapper;
        this.transactionTemplate = transactionTemplate;
        this.idGenerator = idGenerator;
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
        return transactionTemplate.execute(status -> insertUser(loginName, passwordHash));
    }

    /**
     * 公开注册创建用户。不写密码凭证。
     *
     * @param command 注册身份
     * @return 用户记录
     */
    @Override
    public UserRecord createRegistered(RegisteredAccountCommandDTO command) {
        try {
            return transactionTemplate.execute(status -> insertRegistered(command));
        } catch (DuplicateKeyException ex) {
            throw duplicateIdentity(command, ex);
        }
    }

    /**
     * 按 ID 查找用户。
     *
     * @param userId 用户 ID
     * @return 用户记录
     */
    @Override
    public Optional<UserRecord> findById(long userId) {
        UserAccountEntity row = accountMapper.selectById(userId);
        if (row == null) {
            return Optional.empty();
        }
        return Optional.of(new UserRecord(row.getUserId(), row.getLoginName(), row.getStatus()));
    }

    /**
     * 读取密码哈希。
     *
     * @param userId 用户 ID
     * @return 密码哈希
     */
    @Override
    public Optional<String> findPasswordHash(long userId) {
        UserCredentialEntity row = credentialMapper.selectById(userId);
        if (row == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(row.getPasswordHash());
    }

    private UserRecord insertUser(String loginName, String passwordHash) {
        long userId = idGenerator.nextId();
        LocalDateTime now = LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
        UserAccountEntity account = new UserAccountEntity();
        account.setUserId(userId);
        account.setLoginName(loginName);
        account.setRegisterMethod(RegisterMethod.INTERNAL.name());
        account.setStatus(AccountStatus.NORMAL.code());
        account.setCreatedAt(now);
        account.setUpdatedAt(now);
        accountMapper.insert(account);

        UserProfileEntity profile = new UserProfileEntity();
        profile.setUserId(userId);
        profile.setUpdatedAt(now);
        profileMapper.insert(profile);

        if (passwordHash != null) {
            UserCredentialEntity credential = new UserCredentialEntity();
            credential.setUserId(userId);
            credential.setPasswordHash(passwordHash);
            credential.setPasswordAlgo(PasswordHasher.ALGO);
            credential.setUpdatedAt(now);
            credentialMapper.insert(credential);
        }
        return new UserRecord(userId, loginName, AccountStatus.NORMAL.code());
    }

    private UserRecord insertRegistered(RegisteredAccountCommandDTO command) {
        long userId = idGenerator.nextId();
        String loginName = RegisterLimits.PUBLIC_LOGIN_PREFIX + userId;
        LocalDateTime now = LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
        UserAccountEntity account = new UserAccountEntity();
        account.setUserId(userId);
        account.setLoginName(loginName);
        account.setCountryCode(blankToNull(command.getCountryCode()));
        account.setPhone(blankToNull(command.getPhone()));
        account.setEmail(blankToNull(command.getEmail()));
        account.setRegisterMethod(command.methodName());
        account.setAgreementVersion(blankToNull(command.getAgreementVersion()));
        account.setRegisterIp(blankToNull(command.getRegisterIp()));
        account.setStatus(AccountStatus.NORMAL.code());
        account.setCreatedAt(now);
        account.setUpdatedAt(now);
        accountMapper.insert(account);

        UserProfileEntity profile = new UserProfileEntity();
        profile.setUserId(userId);
        profile.setUpdatedAt(now);
        profileMapper.insert(profile);
        return new UserRecord(userId, loginName, AccountStatus.NORMAL.code());
    }

    private static RuntimeException duplicateIdentity(
            RegisteredAccountCommandDTO command, DuplicateKeyException cause) {
        RuntimeException mapped = command.phoneMethod() ? RegisterFaults.phoneExists() : RegisterFaults.emailExists();
        mapped.initCause(cause);
        return mapped;
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
