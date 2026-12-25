package com.gameapi.boot.api.support;

import com.gameapi.admin.service.AdminOperatorStore;
import com.gameapi.admin.service.AuthConfigStore;
import com.gameapi.admin.service.WalletAdjustStore;
import com.gameapi.admin.service.WalletConfigStore;
import com.gameapi.admin.service.WalletExceptionStore;
import com.gameapi.user.service.BankCardStore;
import com.gameapi.user.service.LoginStore;
import com.gameapi.user.service.OauthAuthCodeStore;
import com.gameapi.user.service.OauthIdentityVerifier;
import com.gameapi.user.service.PasswordProofStore;
import com.gameapi.user.service.UserAdminQueryStore;
import com.gameapi.user.service.UserLoginAccountStore;
import com.gameapi.user.service.UserRestrictionStore;
import com.gameapi.user.service.VerifyCodeCountStore;
import com.gameapi.user.service.VerifyCodeSender;
import com.gameapi.user.service.VerifyCodeStore;
import com.gameapi.wallet.service.WalletFreezeQueryStore;
import com.gameapi.wallet.service.WalletFundsStore;
import com.gameapi.wallet.service.WalletQueryStore;
import com.gameapi.wallet.service.WalletStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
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
    @Conditional(MissingUserJdbcCondition.class)
    public InMemoryUserStore memoryUserStore() {
        return new InMemoryUserStore();
    }

    /**
     * 提供测试用绑卡存储。
     *
     * @return 内存绑卡存储
     */
    @Bean
    @ConditionalOnMissingBean(BankCardStore.class)
    @Conditional(MissingUserJdbcCondition.class)
    public InMemoryBankCardStore memoryBankCardStore() {
        return new InMemoryBankCardStore();
    }

    /**
     * 提供测试用登录存储。
     *
     * @param loginAccountStore 登录身份存储
     * @return 内存登录存储
     */
    @Bean
    @Conditional(MissingUserJdbcCondition.class)
    public InMemoryLoginStore memoryLoginStore(UserLoginAccountStore loginAccountStore) {
        return new InMemoryLoginStore(loginAccountStore);
    }

    /**
     * 提供测试用限制存储。
     *
     * @param userStore 内存用户存储
     * @return 内存限制存储
     */
    @Bean
    @Conditional(MissingUserJdbcCondition.class)
    public InMemoryUserRestrictionStore memoryUserRestrictionStore(InMemoryUserStore userStore) {
        return new InMemoryUserRestrictionStore(userStore);
    }

    /**
     * 提供测试用后台用户查询存储。
     *
     * @param userStore 内存用户存储
     * @param loginStore 登录存储
     * @param restrictionStore 限制存储
     * @return 查询存储
     */
    @Bean
    @Conditional(MissingUserJdbcCondition.class)
    public UserAdminQueryStore memoryAdminUserQueryStore(
            InMemoryUserStore userStore, LoginStore loginStore, UserRestrictionStore restrictionStore) {
        return new InMemoryAdminUserQueryStore(userStore, loginStore, restrictionStore);
    }

    /**
     * 提供测试用第三方校验替身。
     *
     * @return 可控校验替身
     */
    @Bean
    @ConditionalOnMissingBean(OauthIdentityVerifier.class)
    public ControllableOauthIdentityVerifier controllableOauthIdentityVerifier() {
        return new ControllableOauthIdentityVerifier();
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

    /**
     * 提供测试用钱包配置存储。
     *
     * @return 内存配置存储
     */
    @Bean
    @ConditionalOnMissingBean(WalletConfigStore.class)
    @Conditional(MissingAdminJdbcCondition.class)
    public InMemoryWalletConfigStore memoryWalletConfigStore() {
        return new InMemoryWalletConfigStore();
    }

    /**
     * 提供测试用调账单存储。
     *
     * @return 内存调账存储
     */
    @Bean
    @ConditionalOnMissingBean(WalletAdjustStore.class)
    @Conditional(MissingAdminJdbcCondition.class)
    public InMemoryWalletAdjustStore memoryWalletAdjustStore() {
        return new InMemoryWalletAdjustStore();
    }

    /**
     * 提供测试用异常队列存储。
     *
     * @return 内存异常存储
     */
    @Bean
    @ConditionalOnMissingBean(WalletExceptionStore.class)
    @Conditional(MissingAdminJdbcCondition.class)
    public InMemoryWalletExceptionStore memoryWalletExceptionStore() {
        return new InMemoryWalletExceptionStore();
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

    /** 仅在未配置用户库 JDBC 时启用内存用户与登录存储。 */
    static final class MissingUserJdbcCondition implements Condition {

        /**
         * 未配置 JDBC URL 时返回 true。
         *
         * @param context 条件上下文
         * @param metadata 注解元数据
         * @return 应启用内存存储时返回 true
         */
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            String jdbcUrl = context.getEnvironment().getProperty("game.user-db.jdbc-url");
            return jdbcUrl == null || jdbcUrl.isBlank();
        }
    }

    /**
     * 提供测试用验证码存储。
     *
     * @return 内存验证码存储
     */
    @Bean
    @ConditionalOnMissingBean(VerifyCodeStore.class)
    public InMemoryVerifyCodeStore memoryVerifyCodeStore() {
        return new InMemoryVerifyCodeStore();
    }

    /**
     * 提供测试用验证码频控计数。与验证码存储共用同一内存实例。
     *
     * @param store 内存验证码存储
     * @return 计数存储
     */
    @Bean
    @ConditionalOnBean(InMemoryVerifyCodeStore.class)
    @ConditionalOnMissingBean(VerifyCodeCountStore.class)
    public VerifyCodeCountStore memoryVerifyCodeCountStore(InMemoryVerifyCodeStore store) {
        return store;
    }

    /**
     * 提供测试用设密证明材料。与验证码存储共用同一内存实例。
     *
     * @param store 内存验证码存储
     * @return 证明材料存储
     */
    @Bean
    @ConditionalOnBean(InMemoryVerifyCodeStore.class)
    @ConditionalOnMissingBean(PasswordProofStore.class)
    public PasswordProofStore memoryPasswordProofStore(InMemoryVerifyCodeStore store) {
        return store;
    }

    /**
     * 提供测试用可控发送替身。
     *
     * @return 发送替身
     */
    @Bean
    @ConditionalOnMissingBean(VerifyCodeSender.class)
    public ControllableVerifyCodeSender controllableVerifyCodeSender() {
        return new ControllableVerifyCodeSender();
    }

    /**
     * 提供测试用授权码一次性消费存储。
     *
     * @return 内存存储
     */
    @Bean
    @ConditionalOnMissingBean(OauthAuthCodeStore.class)
    public InMemoryOauthAuthCodeStore memoryOauthAuthCodeStore() {
        return new InMemoryOauthAuthCodeStore();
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
    public WalletFundsStore memoryWalletFundsStore(WalletStore walletStore, InMemoryWalletQueryStore queryStore) {
        InMemoryWalletFundsStore fundsStore = new InMemoryWalletFundsStore(walletStore);
        fundsStore.setQueryStore(queryStore);
        return fundsStore;
    }

    /**
     * 提供测试用只读查询存储。
     *
     * @param walletStore 钱包存储
     * @return 内存查询存储
     */
    @Bean
    @ConditionalOnMissingBean(WalletQueryStore.class)
    public InMemoryWalletQueryStore memoryWalletQueryStore(WalletStore walletStore) {
        return new InMemoryWalletQueryStore(walletStore);
    }

    /**
     * 提供测试用冻结明细存储。
     *
     * @param walletFundsStore 资金存储
     * @return 冻结查询存储
     */
    @Bean
    @Conditional(MissingWalletJdbcCondition.class)
    @ConditionalOnMissingBean(WalletFreezeQueryStore.class)
    public WalletFreezeQueryStore memoryWalletFreezeQueryStore(WalletFundsStore walletFundsStore) {
        return new InMemoryWalletFreezeQueryStore(walletFundsStore);
    }

    /** 仅在未配置钱包主库 JDBC 时启用内存冻结查询存储。 */
    static final class MissingWalletJdbcCondition implements Condition {

        /**
         * 未配置钱包 JDBC URL 时返回 true。
         *
         * @param context 条件上下文
         * @param metadata 注解元数据
         * @return 应启用内存存储时返回 true
         */
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            String jdbcUrl = context.getEnvironment().getProperty("game.wallet.primary0.jdbc-url");
            return jdbcUrl == null || jdbcUrl.isBlank();
        }
    }
}
