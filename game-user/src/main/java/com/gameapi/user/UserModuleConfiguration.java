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

/**
 * Wires user store, password hasher, and token service.
 */
@Configuration
public class UserModuleConfiguration {

    private static final String STORE_MEMORY = "memory";
    private static final String STORE_JDBC = "jdbc";

    @Bean
    public PasswordHasher passwordHasher() {
        return new PasswordHasher();
    }

    @Bean
    public AccessTokenService accessTokenService(
            @Value("${game.auth.token-secret:}") String secret,
            @Value("${game.auth.token-ttl-seconds:7200}") long ttlSeconds) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("game.auth.token-secret is required");
        }
        return new AccessTokenService(secret, ttlSeconds);
    }

    @Bean
    public SnowflakeIdGenerator snowflakeIdGenerator(
            @Value("${game.user.id-worker-id:1}") long workerId) {
        return new SnowflakeIdGenerator(workerId);
    }

    @Bean
    public UserStore userStore(
            @Value("${game.user.store:jdbc}") String store,
            @Value("${game.runtime.allow-memory-store:false}") boolean allowMemoryStore,
            ObjectProvider<UserAccountMapper> accountMapper,
            ObjectProvider<UserProfileMapper> profileMapper,
            ObjectProvider<UserCredentialMapper> credentialMapper,
            @Qualifier("userTransactionTemplate") ObjectProvider<TransactionTemplate> userTransactionTemplate,
            SnowflakeIdGenerator snowflakeIdGenerator) {
        if (STORE_MEMORY.equals(store)) {
            if (!allowMemoryStore) {
                throw new IllegalStateException("memory user store is forbidden outside tests");
            }
            return new InMemoryUserStore();
        }
        if (!STORE_JDBC.equals(store)) {
            throw new IllegalStateException("game.user.store must be jdbc or memory");
        }
        UserAccountMapper accounts = accountMapper.getIfAvailable();
        UserProfileMapper profiles = profileMapper.getIfAvailable();
        UserCredentialMapper credentials = credentialMapper.getIfAvailable();
        TransactionTemplate tx = userTransactionTemplate.getIfAvailable();
        if (accounts == null || profiles == null || credentials == null || tx == null) {
            throw new IllegalStateException("jdbc user store requires user datasource and mappers");
        }
        return new PlusUserStore(accounts, profiles, credentials, tx, snowflakeIdGenerator);
    }

    @Bean
    @ConditionalOnBean(UserStore.class)
    public UserAccountService userAccountService(UserStore userStore, PasswordHasher passwordHasher,
            AccessTokenService accessTokenService) {
        return new UserAccountService(userStore, passwordHasher, accessTokenService);
    }
}
