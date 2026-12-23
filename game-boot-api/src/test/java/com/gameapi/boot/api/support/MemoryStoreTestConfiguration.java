package com.gameapi.boot.api.support;

import com.gameapi.admin.service.AdminOperatorStore;
import com.gameapi.admin.service.AuthConfigStore;
import com.gameapi.user.service.UserStore;
import com.gameapi.wallet.service.WalletFundsStore;
import com.gameapi.wallet.service.WalletStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.type.AnnotatedTypeMetadata;

/** 无 MySQL 时为接口测试提供内存存储。 */
@Configuration
public class MemoryStoreTestConfiguration {

    /**
     * 提供测试用用户存储。
     *
     * @return 内存用户存储
     */
    @Bean
    @ConditionalOnMissingBean(UserStore.class)
    public UserStore memoryUserStore() {
        return new InMemoryUserStore();
    }

    /**
     * 提供测试用后台存储。同一实例同时承担操作员、角色与审计。
     *
     * @return 内存后台存储
     */
    @Bean
    @ConditionalOnMissingBean(AdminOperatorStore.class)
    @Conditional(MissingAdminJdbcCondition.class)
    public InMemoryAdminStore memoryAdminStore() {
        return new InMemoryAdminStore();
    }

    /**
     * 提供测试用登录注册配置存储。
     *
     * @return 内存配置存储
     */
    @Bean
    @ConditionalOnMissingBean(AuthConfigStore.class)
    @Conditional(MissingAdminJdbcCondition.class)
    public InMemoryAuthConfigStore memoryAuthConfigStore() {
        return new InMemoryAuthConfigStore();
    }

    /** 仅在未配置后台库 JDBC 时启用内存存储。 */
    static final class MissingAdminJdbcCondition implements Condition {

        /**
         * 未配置 JDBC URL 时返回 true。
         *
         * @param context 条件上下文
         * @param metadata 注解元数据
         * @return 应启用内存存储时返回 true
         */
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            String jdbcUrl = context.getEnvironment().getProperty("game.admin-db.jdbc-url");
            return jdbcUrl == null || jdbcUrl.isBlank();
        }
    }

    /**
     * 提供测试用钱包存储。
     *
     * @return 内存钱包存储
     */
    @Bean
    @ConditionalOnMissingBean(WalletStore.class)
    public WalletStore memoryWalletStore() {
        return new InMemoryWalletStore();
    }

    /**
     * 提供测试用资金存储。
     *
     * @param walletStore 钱包存储
     * @return 内存资金存储
     */
    @Bean
    @ConditionalOnMissingBean(WalletFundsStore.class)
    public WalletFundsStore memoryWalletFundsStore(WalletStore walletStore) {
        return new InMemoryWalletFundsStore(walletStore);
    }
}
