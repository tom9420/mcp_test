package com.gameapi.user;

import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Wires user store, password hasher, and token service.
 */
@Configuration
public class UserModuleConfiguration {

    @Bean
    public PasswordHasher passwordHasher() {
        return new PasswordHasher();
    }

    @Bean
    public AccessTokenService accessTokenService(
            @Value("${game.auth.token-secret:}") String secret,
            @Value("${game.auth.token-ttl-seconds:7200}") long ttlSeconds) {
        if (secret == null || secret.isBlank()) {
            return new AccessTokenService("dev-only-change-me", ttlSeconds);
        }
        return new AccessTokenService(secret, ttlSeconds);
    }

    @Bean
    @ConditionalOnProperty(prefix = "game.user", name = "store", havingValue = "memory")
    public UserStore inMemoryUserStore() {
        return new InMemoryUserStore();
    }

    @Bean
    @ConditionalOnBean(name = "userDataSource")
    @ConditionalOnProperty(prefix = "game.user", name = "store", havingValue = "jdbc", matchIfMissing = true)
    public UserStore jdbcUserStore(@Qualifier("userDataSource") DataSource userDataSource) {
        return new JdbcUserStore(new JdbcTemplate(userDataSource));
    }

    @Bean
    @ConditionalOnProperty(prefix = "game.user", name = "store", havingValue = "jdbc", matchIfMissing = true)
    @ConditionalOnMissingBean(UserStore.class)
    public UserStore fallbackMemoryUserStore() {
        return new InMemoryUserStore();
    }

    @Bean
    @ConditionalOnBean(UserStore.class)
    public UserAccountService userAccountService(UserStore userStore, PasswordHasher passwordHasher,
            AccessTokenService accessTokenService) {
        return new UserAccountService(userStore, passwordHasher, accessTokenService);
    }
}
