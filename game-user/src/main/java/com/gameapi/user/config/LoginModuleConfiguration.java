package com.gameapi.user.config;

import com.gameapi.shard.config.UserDataSourceProperties;
import com.gameapi.user.admin.mapper.UserAdminQueryMapper;
import com.gameapi.user.login.mapper.UserDeviceMapper;
import com.gameapi.user.login.mapper.UserOauthBindingMapper;
import com.gameapi.user.login.mapper.UserPasswordLockMapper;
import com.gameapi.user.mapper.UserAccountMapper;
import com.gameapi.user.mapper.UserCredentialMapper;
import com.gameapi.user.mapper.UserProfileMapper;
import com.gameapi.user.oauth.EnvOauthIdentityVerifier;
import com.gameapi.user.oauth.OauthHttpSupport;
import com.gameapi.user.restriction.mapper.UserRestrictionMapper;
import com.gameapi.user.service.LoginStore;
import com.gameapi.user.service.OauthIdentityVerifier;
import com.gameapi.user.service.PlusLoginStore;
import com.gameapi.user.service.PlusUserAdminQueryStore;
import com.gameapi.user.service.PlusUserLoginAccountStore;
import com.gameapi.user.service.PlusUserProfileQueryStore;
import com.gameapi.user.service.PlusUserRestrictionStore;
import com.gameapi.user.service.SnowflakeIdGenerator;
import com.gameapi.user.service.UserAdminQueryStore;
import com.gameapi.user.service.UserLoginAccountStore;
import com.gameapi.user.service.UserProfileQueryStore;
import com.gameapi.user.service.UserRestrictionStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

/** 装配登录身份、绑定存储与第三方校验端口。 */
@Configuration
public class LoginModuleConfiguration {

    private static final String JDBC_URL = "jdbc-url";

    /**
     * 在用户库数据源存在时创建登录身份存储。
     *
     * @param accountMapper 账户 Mapper
     * @param profileMapper 资料 Mapper
     * @param credentialMapper 凭证 Mapper
     * @param userTransactionTemplate 用户库事务模板
     * @param snowflakeIdGenerator ID 生成器
     * @return 登录身份存储
     */
    @Bean
    @ConditionalOnProperty(prefix = UserDataSourceProperties.PREFIX, name = JDBC_URL)
    public UserLoginAccountStore userLoginAccountStore(
            UserAccountMapper accountMapper,
            UserProfileMapper profileMapper,
            UserCredentialMapper credentialMapper,
            @Qualifier(UserModuleConfiguration.USER_TX) TransactionTemplate userTransactionTemplate,
            SnowflakeIdGenerator snowflakeIdGenerator) {
        return new PlusUserLoginAccountStore(
                accountMapper, profileMapper, credentialMapper, userTransactionTemplate, snowflakeIdGenerator);
    }

    /**
     * 在用户库数据源存在时创建个人中心资料查询存储。
     *
     * @param accountMapper 账户 Mapper
     * @param profileMapper 资料 Mapper
     * @param credentialMapper 凭证 Mapper
     * @return 资料查询存储
     */
    @Bean
    @ConditionalOnProperty(prefix = UserDataSourceProperties.PREFIX, name = JDBC_URL)
    public UserProfileQueryStore userProfileQueryStore(
            UserAccountMapper accountMapper, UserProfileMapper profileMapper, UserCredentialMapper credentialMapper) {
        return new PlusUserProfileQueryStore(accountMapper, profileMapper, credentialMapper);
    }

    /**
     * 在用户库数据源存在时创建登录存储。
     *
     * @param oauthMapper 绑定 Mapper
     * @param lockMapper 锁定 Mapper
     * @param deviceMapper 设备 Mapper
     * @param userTransactionTemplate 用户库事务模板
     * @param loginAccountStore 登录身份存储
     * @return 登录存储
     */
    @Bean
    @ConditionalOnProperty(prefix = UserDataSourceProperties.PREFIX, name = JDBC_URL)
    public LoginStore loginStore(
            UserOauthBindingMapper oauthMapper,
            UserPasswordLockMapper lockMapper,
            UserDeviceMapper deviceMapper,
            @Qualifier(UserModuleConfiguration.USER_TX) TransactionTemplate userTransactionTemplate,
            UserLoginAccountStore loginAccountStore) {
        return new PlusLoginStore(oauthMapper, lockMapper, deviceMapper, userTransactionTemplate, loginAccountStore);
    }

    /**
     * 提供生产第三方校验器。测试可替换该端口。
     *
     * @return 第三方校验器
     */
    @Bean
    @ConditionalOnMissingBean(OauthIdentityVerifier.class)
    public OauthIdentityVerifier oauthIdentityVerifier() {
        return new EnvOauthIdentityVerifier(new OauthHttpSupport());
    }

    /**
     * 在用户库数据源存在时创建限制存储。
     *
     * @param accountMapper 账户 Mapper
     * @param restrictionMapper 限制 Mapper
     * @param userTransactionTemplate 用户库事务
     * @param snowflakeIdGenerator ID 生成器
     * @return 限制存储
     */
    @Bean
    @ConditionalOnProperty(prefix = UserDataSourceProperties.PREFIX, name = JDBC_URL)
    public UserRestrictionStore userRestrictionStore(
            UserAccountMapper accountMapper,
            UserRestrictionMapper restrictionMapper,
            @Qualifier(UserModuleConfiguration.USER_TX) TransactionTemplate userTransactionTemplate,
            SnowflakeIdGenerator snowflakeIdGenerator) {
        return new PlusUserRestrictionStore(
                accountMapper, restrictionMapper, userTransactionTemplate, snowflakeIdGenerator);
    }

    /**
     * 在用户库数据源存在时创建后台用户查询存储。
     *
     * @param queryMapper 列表 Mapper
     * @param accountMapper 账户 Mapper
     * @param profileMapper 资料 Mapper
     * @return 查询存储
     */
    @Bean
    @ConditionalOnProperty(prefix = UserDataSourceProperties.PREFIX, name = JDBC_URL)
    public UserAdminQueryStore userAdminQueryStore(
            UserAdminQueryMapper queryMapper, UserAccountMapper accountMapper, UserProfileMapper profileMapper) {
        return new PlusUserAdminQueryStore(queryMapper, accountMapper, profileMapper);
    }
}
