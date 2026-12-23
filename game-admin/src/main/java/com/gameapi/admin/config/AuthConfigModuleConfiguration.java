package com.gameapi.admin.config;

import com.gameapi.admin.mapper.AuthConfigMapper;
import com.gameapi.admin.service.AdminAuditStore;
import com.gameapi.admin.service.AdminAuthService;
import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.admin.service.AuthConfigStore;
import com.gameapi.admin.service.PlusAuthConfigStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

/** 装配登录注册配置存储与发布服务。 */
@Configuration
public class AuthConfigModuleConfiguration {

    /**
     * 在后台库数据源存在时创建登录注册配置存储。
     *
     * @param authConfigMapper 配置 Mapper
     * @param adminTransactionTemplate 事务模板
     * @return 配置存储
     */
    @Bean
    @ConditionalOnProperty(prefix = AdminDataSourceProperties.PREFIX, name = AdminModuleConfiguration.JDBC_URL_PROPERTY)
    public AuthConfigStore authConfigStore(
            AuthConfigMapper authConfigMapper,
            @Qualifier(AdminModuleConfiguration.TX_BEAN) TransactionTemplate adminTransactionTemplate) {
        return new PlusAuthConfigStore(authConfigMapper, adminTransactionTemplate);
    }

    /**
     * 提供登录注册配置服务。
     *
     * @param authConfigStore 配置存储
     * @param auditStore 审计存储
     * @param adminAuthService 认证服务
     * @return 配置服务
     */
    @Bean
    @ConditionalOnBean({AuthConfigStore.class, AdminAuditStore.class, AdminAuthService.class})
    public AuthConfigService authConfigService(
            AuthConfigStore authConfigStore, AdminAuditStore auditStore, AdminAuthService adminAuthService) {
        AuthConfigService service = new AuthConfigService(authConfigStore, auditStore, adminAuthService);
        authConfigStore.ensureSeed();
        return service;
    }
}
