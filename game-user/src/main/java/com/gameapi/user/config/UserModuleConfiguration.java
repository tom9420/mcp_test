package com.gameapi.user.config;

import com.gameapi.shard.config.UserDataSourceProperties;
import com.gameapi.user.mapper.UserAccountMapper;
import com.gameapi.user.mapper.UserCredentialMapper;
import com.gameapi.user.mapper.UserProfileMapper;
import com.gameapi.user.service.AccessTokenService;
import com.gameapi.user.service.PasswordHasher;
import com.gameapi.user.service.PlusUserStore;
import com.gameapi.user.service.RegisterService;
import com.gameapi.user.service.SnowflakeIdGenerator;
import com.gameapi.user.service.UserAccountService;
import com.gameapi.user.service.UserLoginRestrictionGuard;
import com.gameapi.user.service.UserStore;
import com.gameapi.user.service.VerifyCodeHasher;
import com.gameapi.user.service.VerifyCodeStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

/** 装配用户存储、密码哈希与 Token 服务。 */
@Configuration
public class UserModuleConfiguration {

    static final String USER_TX = "userTransactionTemplate";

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
     * 在用户库数据源存在时创建 JDBC 用户存储。
     *
     * @param accountMapper 账户 Mapper
     * @param profileMapper 资料 Mapper
     * @param credentialMapper 凭证 Mapper
     * @param userTransactionTemplate 用户库事务模板
     * @param snowflakeIdGenerator ID 生成器
     * @return 用户存储
     */
    @Bean
    @ConditionalOnProperty(prefix = UserDataSourceProperties.PREFIX, name = "jdbc-url")
    public UserStore userStore(
            UserAccountMapper accountMapper,
            UserProfileMapper profileMapper,
            UserCredentialMapper credentialMapper,
            @Qualifier(USER_TX) TransactionTemplate userTransactionTemplate,
            SnowflakeIdGenerator snowflakeIdGenerator) {
        return new PlusUserStore(
                accountMapper, profileMapper, credentialMapper, userTransactionTemplate, snowflakeIdGenerator);
    }

    /**
     * 提供用户账户服务。
     *
     * @param userStore 用户存储
     * @param passwordHasher 密码哈希器
     * @param accessTokenService Token 服务
     * @param loginRestrictionGuard 登录限制守卫
     * @return 用户账户服务
     */
    @Bean
    @ConditionalOnBean(UserStore.class)
    public UserAccountService userAccountService(
            UserStore userStore,
            PasswordHasher passwordHasher,
            AccessTokenService accessTokenService,
            UserLoginRestrictionGuard loginRestrictionGuard) {
        return new UserAccountService(userStore, passwordHasher, accessTokenService, loginRestrictionGuard);
    }

    /**
     * 提供公开注册服务。
     *
     * @param userStore 用户存储
     * @param accessTokenService Token 服务
     * @param verifyCodeStore 验证码存储
     * @param verifyCodeHasher 令牌哈希器
     * @return 注册服务
     */
    @Bean
    @ConditionalOnBean({UserStore.class, VerifyCodeStore.class})
    public RegisterService registerService(
            UserStore userStore,
            AccessTokenService accessTokenService,
            VerifyCodeStore verifyCodeStore,
            VerifyCodeHasher verifyCodeHasher) {
        return new RegisterService(userStore, accessTokenService, verifyCodeStore, verifyCodeHasher);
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
