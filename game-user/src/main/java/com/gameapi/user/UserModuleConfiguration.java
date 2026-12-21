package com.gameapi.user;

import com.gameapi.user.mapper.UserAccountMapper;
import com.gameapi.user.mapper.UserCredentialMapper;
import com.gameapi.user.mapper.UserProfileMapper;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

/** 装配用户存储、密码哈希与 Token 服务。 */
@Configuration
public class UserModuleConfiguration {

    /** STORE_MEMORY。 */
    private static final String STORE_MEMORY = "memory";

    /** STORE_JDBC。 */
    private static final String STORE_JDBC = "jdbc";

    /** STORE_MYSQL。 */
    private static final String STORE_MYSQL = "mysql";

    /**
     * 提供密码哈希器。
     *
     * @return 密码哈希器
     */
    @Bean
    public PasswordHasher passwordHasher() {
        return new PasswordHasher();
    }

    /**
     * 提供 Token 服务。
     *
     * @param secret HMAC 密钥
     * @param ttlSeconds 默认有效秒数
     * @return Token 服务
     */
    @Bean
    public AccessTokenService accessTokenService(
            @Value("${game.auth.token-secret:}") String secret,
            @Value("${game.auth.token-ttl-seconds:7200}") long ttlSeconds) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("game.auth.token-secret is required");
        }
        return new AccessTokenService(secret, ttlSeconds);
    }

    /**
     * 提供雪花 ID 生成器。
     *
     * @param workerId 工作节点编号
     * @return ID 生成器
     */
    @Bean
    public SnowflakeIdGenerator snowflakeIdGenerator(@Value("${game.user.id-worker-id}") String workerId) {
        return new SnowflakeIdGenerator(parseWorkerId(workerId));
    }

    /**
     * 聚合用户持久化依赖。
     *
     * @param accountMapper 账户 Mapper
     * @param profileMapper 资料 Mapper
     * @param credentialMapper 凭证 Mapper
     * @param userTransactionTemplate 用户库事务模板
     * @return 持久化支持对象
     */
    @Bean
    public UserPersistenceSupport userPersistenceSupport(
            ObjectProvider<UserAccountMapper> accountMapper,
            ObjectProvider<UserProfileMapper> profileMapper,
            ObjectProvider<UserCredentialMapper> credentialMapper,
            @Qualifier("userTransactionTemplate") ObjectProvider<TransactionTemplate> userTransactionTemplate) {
        return new UserPersistenceSupport(accountMapper, profileMapper, credentialMapper, userTransactionTemplate);
    }

    /**
     * 按配置选择内存或 JDBC 用户存储。
     *
     * @param store 存储类型
     * @param allowMemoryStore 是否允许内存存储
     * @param persistenceSupport 持久化依赖
     * @param snowflakeIdGenerator ID 生成器
     * @return 用户存储
     */
    @Bean
    public UserStore userStore(
            @Value("${game.user.store:jdbc}") String store,
            @Value("${game.runtime.allow-memory-store:false}") boolean allowMemoryStore,
            UserPersistenceSupport persistenceSupport,
            SnowflakeIdGenerator snowflakeIdGenerator) {
        if (STORE_MEMORY.equals(store)) {
            if (!allowMemoryStore) {
                throw new IllegalStateException("memory user store is forbidden outside tests");
            }
            return new InMemoryUserStore();
        }
        if (!isMysqlStore(store)) {
            throw new IllegalStateException("game.user.store must be mysql, jdbc or memory");
        }
        return persistenceSupport.jdbcStore(snowflakeIdGenerator);
    }

    /**
     * 提供用户账户服务。
     *
     * @param userStore 用户存储
     * @param passwordHasher 密码哈希器
     * @param accessTokenService Token 服务
     * @return 用户账户服务
     */
    @Bean
    @ConditionalOnBean(UserStore.class)
    public UserAccountService userAccountService(
            UserStore userStore, PasswordHasher passwordHasher, AccessTokenService accessTokenService) {
        return new UserAccountService(userStore, passwordHasher, accessTokenService);
    }

    private static boolean isMysqlStore(String store) {
        return STORE_JDBC.equals(store) || STORE_MYSQL.equals(store);
    }

    private static long parseWorkerId(String workerId) {
        if (workerId == null || workerId.isBlank()) {
            throw new IllegalStateException("game.user.id-worker-id is required");
        }
        try {
            return Long.parseLong(workerId.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalStateException("game.user.id-worker-id must be an integer", ex);
        }
    }
}
