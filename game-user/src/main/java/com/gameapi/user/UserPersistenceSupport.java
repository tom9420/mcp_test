package com.gameapi.user;

import com.gameapi.user.mapper.UserAccountMapper;
import com.gameapi.user.mapper.UserCredentialMapper;
import com.gameapi.user.mapper.UserProfileMapper;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.support.TransactionTemplate;

/** 聚合用户库 Mapper 与事务模板，避免配置方法参数过多。 */
@Getter
@RequiredArgsConstructor
public class UserPersistenceSupport {

    /** 账户 Mapper。 */
    private final ObjectProvider<UserAccountMapper> accountMapper;

    /** 资料 Mapper。 */
    private final ObjectProvider<UserProfileMapper> profileMapper;

    /** 凭证 Mapper。 */
    private final ObjectProvider<UserCredentialMapper> credentialMapper;

    /** 用户库事务模板。 */
    private final ObjectProvider<TransactionTemplate> userTransactionTemplate;

    /**
     * 在依赖齐全时创建 JDBC 用户存储。
     *
     * @param snowflakeIdGenerator ID 生成器
     * @return 用户存储
     */
    public UserStore jdbcStore(SnowflakeIdGenerator snowflakeIdGenerator) {
        UserAccountMapper accounts = accountMapper.getIfAvailable();
        UserProfileMapper profiles = profileMapper.getIfAvailable();
        UserCredentialMapper credentials = credentialMapper.getIfAvailable();
        TransactionTemplate tx = userTransactionTemplate.getIfAvailable();
        if (accounts == null || profiles == null || credentials == null || tx == null) {
            throw new IllegalStateException("jdbc user store requires user datasource and mappers");
        }
        return new PlusUserStore(accounts, profiles, credentials, tx, snowflakeIdGenerator);
    }
}
