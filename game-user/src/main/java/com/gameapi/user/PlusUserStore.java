package com.gameapi.user;

import com.gameapi.common.AccountStatuses;
import com.gameapi.common.UtcTimes;
import com.gameapi.user.entity.UserAccountEntity;
import com.gameapi.user.entity.UserCredentialEntity;
import com.gameapi.user.entity.UserProfileEntity;
import com.gameapi.user.mapper.UserAccountMapper;
import com.gameapi.user.mapper.UserCredentialMapper;
import com.gameapi.user.mapper.UserProfileMapper;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * User-db persistence via MyBatis-Plus. Registration writes only the user database.
 */
public final class PlusUserStore implements UserStore {

    private final UserAccountMapper accountMapper;
    private final UserProfileMapper profileMapper;
    private final UserCredentialMapper credentialMapper;
    private final TransactionTemplate transactionTemplate;
    private final SnowflakeIdGenerator idGenerator;

    public PlusUserStore(UserAccountMapper accountMapper, UserProfileMapper profileMapper,
            UserCredentialMapper credentialMapper, TransactionTemplate transactionTemplate,
            SnowflakeIdGenerator idGenerator) {
        this.accountMapper = accountMapper;
        this.profileMapper = profileMapper;
        this.credentialMapper = credentialMapper;
        this.transactionTemplate = transactionTemplate;
        this.idGenerator = idGenerator;
    }

    @Override
    public UserRecord create(String loginName, String passwordHash) {
        return transactionTemplate.execute(status -> insertUser(loginName, passwordHash));
    }

    @Override
    public Optional<UserRecord> findById(long userId) {
        UserAccountEntity row = accountMapper.selectById(userId);
        if (row == null) {
            return Optional.empty();
        }
        return Optional.of(new UserRecord(row.getUserId(), row.getLoginName(), row.getStatus()));
    }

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
        account.setStatus(AccountStatuses.NORMAL);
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
        return new UserRecord(userId, loginName, AccountStatuses.NORMAL);
    }
}
