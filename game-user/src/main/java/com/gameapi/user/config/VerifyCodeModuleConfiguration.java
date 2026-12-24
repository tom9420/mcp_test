package com.gameapi.user.config;

import com.gameapi.user.redis.RedisOauthAuthCodeAccess;
import com.gameapi.user.redis.RedisPasswordProofAccess;
import com.gameapi.user.redis.RedisVerifyCodeAccess;
import com.gameapi.user.redis.RedisVerifyCodeCountAccess;
import com.gameapi.user.send.UnconfiguredVerifyCodeSender;
import com.gameapi.user.service.OauthAuthCodeStore;
import com.gameapi.user.service.PasswordProofStore;
import com.gameapi.user.service.VerifyCodeCountStore;
import com.gameapi.user.service.VerifyCodeHasher;
import com.gameapi.user.service.VerifyCodeLimitSource;
import com.gameapi.user.service.VerifyCodeSender;
import com.gameapi.user.service.VerifyCodeService;
import com.gameapi.user.service.VerifyCodeStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

/** 装配验证码哈希、Redis 存储与默认可替换发送端口。 */
@Configuration
public class VerifyCodeModuleConfiguration {

    private static final String REDIS_FACTORY_BEAN = "verifyCodeRedisConnectionFactory";

    private static final String REDIS_TEMPLATE_BEAN = "verifyCodeRedisTemplate";

    /**
     * 提供验证码哈希器。
     *
     * @param secret HMAC 密钥
     * @return 哈希器
     */
    @Bean
    public VerifyCodeHasher verifyCodeHasher(@Value("${game.auth.code-hmac-secret:}") String secret) {
        return new VerifyCodeHasher(secret);
    }

    /**
     * 在配置了 Redis 主机时创建连接工厂。
     *
     * @param host Redis 主机
     * @param port Redis 端口
     * @param password Redis 密码
     * @return 连接工厂
     */
    @Bean
    @ConditionalOnExpression("T(org.springframework.util.StringUtils).hasText('${game.redis.host:}')")
    public LettuceConnectionFactory verifyCodeRedisConnectionFactory(
            @Value("${game.redis.host}") String host,
            @Value("${game.redis.port:6379}") int port,
            @Value("${game.redis.password:}") String password) {
        RedisStandaloneConfiguration standalone = new RedisStandaloneConfiguration(host, port);
        if (password != null && !password.isBlank()) {
            standalone.setPassword(RedisPassword.of(password));
        }
        LettuceConnectionFactory factory = new LettuceConnectionFactory(standalone);
        factory.afterPropertiesSet();
        return factory;
    }

    /**
     * 提供字符串 Redis 模板。
     *
     * @param factory 连接工厂
     * @return Redis 模板
     */
    @Bean
    @ConditionalOnBean(name = REDIS_FACTORY_BEAN)
    public StringRedisTemplate verifyCodeRedisTemplate(
            @Qualifier(REDIS_FACTORY_BEAN) LettuceConnectionFactory factory) {
        return new StringRedisTemplate(factory);
    }

    /**
     * 提供 Redis 验证码存储。
     *
     * @param redis Redis 模板
     * @return 存储
     */
    @Bean
    @ConditionalOnBean(name = REDIS_TEMPLATE_BEAN)
    public VerifyCodeStore redisVerifyCodeStore(@Qualifier(REDIS_TEMPLATE_BEAN) StringRedisTemplate redis) {
        return new RedisVerifyCodeAccess(redis);
    }

    /**
     * 提供 Redis 设密证明材料存储。
     *
     * @param redis Redis 模板
     * @return 证明材料存储
     */
    @Bean
    @ConditionalOnBean(name = REDIS_TEMPLATE_BEAN)
    public PasswordProofStore redisPasswordProofStore(@Qualifier(REDIS_TEMPLATE_BEAN) StringRedisTemplate redis) {
        return new RedisPasswordProofAccess(redis);
    }

    /**
     * 提供 Redis 频控计数存储。
     *
     * @param redis Redis 模板
     * @return 计数存储
     */
    @Bean
    @ConditionalOnBean(name = REDIS_TEMPLATE_BEAN)
    public VerifyCodeCountStore redisVerifyCodeCountStore(@Qualifier(REDIS_TEMPLATE_BEAN) StringRedisTemplate redis) {
        return new RedisVerifyCodeCountAccess(redis);
    }

    /**
     * 提供 Redis 授权码一次性消费存储。
     *
     * @param redis Redis 模板
     * @return 存储
     */
    @Bean
    @ConditionalOnBean(name = REDIS_TEMPLATE_BEAN)
    public OauthAuthCodeStore redisOauthAuthCodeStore(@Qualifier(REDIS_TEMPLATE_BEAN) StringRedisTemplate redis) {
        return new RedisOauthAuthCodeAccess(redis);
    }

    /**
     * 未接入供应商时使用失败关闭的发送端口。
     *
     * @return 发送端口
     */
    @Bean
    @ConditionalOnMissingBean(VerifyCodeSender.class)
    public VerifyCodeSender unconfiguredVerifyCodeSender() {
        return new UnconfiguredVerifyCodeSender();
    }

    /**
     * 提供验证码服务。
     *
     * @param store 存储
     * @param countStore 频控计数
     * @param sender 发送端口
     * @param limitSource 已发布配置
     * @param hasher 哈希器
     * @return 验证码服务
     */
    @Bean
    public VerifyCodeService verifyCodeService(
            VerifyCodeStore store,
            VerifyCodeCountStore countStore,
            VerifyCodeSender sender,
            VerifyCodeLimitSource limitSource,
            VerifyCodeHasher hasher) {
        return new VerifyCodeService(store, countStore, sender, limitSource, hasher);
    }
}
