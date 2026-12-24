package com.gameapi.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gameapi.common.enums.AccountStatus;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.constant.RegisterLimits;
import com.gameapi.user.enums.RegisterMethod;
import com.gameapi.user.mapper.UserAccountMapper;
import com.gameapi.user.mapper.UserCredentialMapper;
import com.gameapi.user.mapper.UserProfileMapper;
import com.gameapi.user.model.dto.LoginAccountDTO;
import com.gameapi.user.model.dto.UserRecord;
import com.gameapi.user.model.entity.UserAccountEntity;
import com.gameapi.user.model.entity.UserCredentialEntity;
import com.gameapi.user.model.entity.UserProfileEntity;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.transaction.support.TransactionTemplate;

/** 通过 MyBatis-Plus 读取登录身份。复用 user_account 的手机号与邮箱列。 */
public final class PlusUserLoginAccountStore implements UserLoginAccountStore {

    private final UserAccountMapper accountMapper;
    private final UserProfileMapper profileMapper;
    private final UserCredentialMapper credentialMapper;
    private final TransactionTemplate transactionTemplate;
    private final SnowflakeIdGenerator idGenerator;
    private final PlusPhoneBindWriter phoneBindWriter;

    /**
     * 构造登录身份存储。
     *
     * @param accountMapper 账户 Mapper
     * @param profileMapper 资料 Mapper
     * @param credentialMapper 凭证 Mapper
     * @param transactionTemplate 事务模板
     * @param idGenerator ID 生成器
     */
    public PlusUserLoginAccountStore(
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
        this.phoneBindWriter = new PlusPhoneBindWriter(accountMapper, transactionTemplate);
    }

    /**
     * 按规范化国家码与手机号查找登录账户。
     *
     * @param countryCode 规范化国家码
     * @param phone 规范化手机号
     * @return 登录账户
     */
    @Override
    public Optional<LoginAccountDTO> findLoginByPhone(String countryCode, String phone) {
        LambdaQueryWrapper<UserAccountEntity> query = identityQuery();
        query.eq(UserAccountEntity::getCountryCode, countryCode).eq(UserAccountEntity::getPhone, phone);
        return Optional.ofNullable(accountMapper.selectOne(query)).map(PlusUserLoginAccountStore::toLoginAccount);
    }

    /**
     * 按小写邮箱查找登录账户。
     *
     * @param email 小写邮箱
     * @return 登录账户
     */
    @Override
    public Optional<LoginAccountDTO> findLoginByEmail(String email) {
        LambdaQueryWrapper<UserAccountEntity> query = identityQuery();
        query.eq(UserAccountEntity::getEmail, email);
        return Optional.ofNullable(accountMapper.selectOne(query)).map(PlusUserLoginAccountStore::toLoginAccount);
    }

    /**
     * 按用户 ID 读取登录账户身份。
     *
     * @param userId 用户 ID
     * @return 登录账户
     */
    @Override
    public Optional<LoginAccountDTO> findLoginById(long userId) {
        UserAccountEntity row = accountMapper.selectById(userId);
        if (row == null) {
            return Optional.empty();
        }
        return Optional.of(toLoginAccount(row));
    }

    /**
     * 第三方首次登录创建账号。不写手机号、邮箱或密码。
     *
     * @return 用户记录
     */
    @Override
    public UserRecord createOauthAccount() {
        return transactionTemplate.execute(status -> insertOauthAccount());
    }

    /**
     * 写入或覆盖密码哈希。测试夹具与后续设密共用。
     *
     * @param userId 用户 ID
     * @param passwordHash 密码哈希
     */
    @Override
    public void savePasswordHash(long userId, String passwordHash) {
        transactionTemplate.executeWithoutResult(status -> upsertCredential(userId, passwordHash));
    }

    /**
     * 首次绑定手机号。已绑定或号码被占用时失败。
     *
     * @param userId 用户 ID
     * @param countryCode 规范化国家码
     * @param phone 规范化手机号
     */
    @Override
    public void bindPhone(long userId, String countryCode, String phone) {
        phoneBindWriter.bindPhone(userId, countryCode, phone);
    }

    private UserRecord insertOauthAccount() {
        long userId = idGenerator.nextId();
        String loginName = RegisterLimits.PUBLIC_LOGIN_PREFIX + userId;
        LocalDateTime now = LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
        UserAccountEntity account = new UserAccountEntity();
        account.setUserId(userId);
        account.setLoginName(loginName);
        account.setRegisterMethod(RegisterMethod.OAUTH.name());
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

    private void upsertCredential(long userId, String passwordHash) {
        LocalDateTime now = LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
        UserCredentialEntity existing = credentialMapper.selectById(userId);
        if (existing == null) {
            UserCredentialEntity credential = new UserCredentialEntity();
            credential.setUserId(userId);
            credential.setPasswordHash(passwordHash);
            credential.setPasswordAlgo(PasswordHasher.ALGO);
            credential.setUpdatedAt(now);
            credentialMapper.insert(credential);
            return;
        }
        existing.setPasswordHash(passwordHash);
        existing.setPasswordAlgo(PasswordHasher.ALGO);
        existing.setUpdatedAt(now);
        credentialMapper.updateById(existing);
    }

    private static LambdaQueryWrapper<UserAccountEntity> identityQuery() {
        LambdaQueryWrapper<UserAccountEntity> query = new LambdaQueryWrapper<>();
        query.select(
                UserAccountEntity::getUserId,
                UserAccountEntity::getStatus,
                UserAccountEntity::getCountryCode,
                UserAccountEntity::getPhone,
                UserAccountEntity::getEmail,
                UserAccountEntity::getRegisterMethod);
        return query;
    }

    private static LoginAccountDTO toLoginAccount(UserAccountEntity row) {
        return LoginAccountDTO.builder()
                .userId(row.getUserId())
                .status(row.getStatus())
                .countryCode(row.getCountryCode())
                .phone(row.getPhone())
                .email(row.getEmail())
                .registerMethod(row.getRegisterMethod())
                .build();
    }
}
