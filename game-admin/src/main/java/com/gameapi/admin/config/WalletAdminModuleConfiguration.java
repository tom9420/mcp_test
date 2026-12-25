package com.gameapi.admin.config;

import com.gameapi.admin.mapper.WalletAdjustMapper;
import com.gameapi.admin.mapper.WalletConfigMapper;
import com.gameapi.admin.mapper.WalletExceptionActionMapper;
import com.gameapi.admin.mapper.WalletExceptionMapper;
import com.gameapi.admin.service.AdminAuditStore;
import com.gameapi.admin.service.AdminAuthService;
import com.gameapi.admin.service.PlusWalletAdjustStore;
import com.gameapi.admin.service.PlusWalletConfigStore;
import com.gameapi.admin.service.PlusWalletExceptionStore;
import com.gameapi.admin.service.WalletAdjustStore;
import com.gameapi.admin.service.WalletConfigService;
import com.gameapi.admin.service.WalletConfigStore;
import com.gameapi.admin.service.WalletExceptionService;
import com.gameapi.admin.service.WalletExceptionStore;
import com.gameapi.user.service.SnowflakeIdGenerator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

/** 装配钱包配置、调账单与异常队列存储。 */
@Configuration
public class WalletAdminModuleConfiguration {

    /**
     * 在后台库数据源存在时创建钱包配置存储。
     *
     * @param walletConfigMapper 配置 Mapper
     * @param adminTransactionTemplate 事务模板
     * @return 配置存储
     */
    @Bean
    @ConditionalOnProperty(prefix = AdminDataSourceProperties.PREFIX, name = AdminModuleConfiguration.JDBC_URL_PROPERTY)
    public WalletConfigStore walletConfigStore(
            WalletConfigMapper walletConfigMapper,
            @Qualifier(AdminModuleConfiguration.TX_BEAN) TransactionTemplate adminTransactionTemplate) {
        return new PlusWalletConfigStore(walletConfigMapper, adminTransactionTemplate);
    }

    /**
     * 在后台库数据源存在时创建调账存储。
     *
     * @param walletAdjustMapper 调账 Mapper
     * @return 调账存储
     */
    @Bean
    @ConditionalOnProperty(prefix = AdminDataSourceProperties.PREFIX, name = AdminModuleConfiguration.JDBC_URL_PROPERTY)
    public WalletAdjustStore walletAdjustStore(WalletAdjustMapper walletAdjustMapper) {
        return new PlusWalletAdjustStore(walletAdjustMapper);
    }

    /**
     * 在后台库数据源存在时创建异常存储。
     *
     * @param exceptionMapper 异常 Mapper
     * @param actionMapper 处理记录 Mapper
     * @param adminTransactionTemplate 事务模板
     * @param snowflakeIdGenerator ID 生成器
     * @return 异常存储
     */
    @Bean
    @ConditionalOnProperty(prefix = AdminDataSourceProperties.PREFIX, name = AdminModuleConfiguration.JDBC_URL_PROPERTY)
    public WalletExceptionStore walletExceptionStore(
            WalletExceptionMapper exceptionMapper,
            WalletExceptionActionMapper actionMapper,
            @Qualifier(AdminModuleConfiguration.TX_BEAN) TransactionTemplate adminTransactionTemplate,
            SnowflakeIdGenerator snowflakeIdGenerator) {
        return new PlusWalletExceptionStore(
                exceptionMapper, actionMapper, adminTransactionTemplate, snowflakeIdGenerator);
    }

    /**
     * 提供钱包配置服务。
     *
     * @param walletConfigStore 配置存储
     * @param auditStore 审计存储
     * @param adminAuthService 认证服务
     * @return 配置服务
     */
    @Bean
    @ConditionalOnBean({WalletConfigStore.class, AdminAuditStore.class, AdminAuthService.class})
    public WalletConfigService walletConfigService(
            WalletConfigStore walletConfigStore, AdminAuditStore auditStore, AdminAuthService adminAuthService) {
        WalletConfigService service = new WalletConfigService(walletConfigStore, auditStore, adminAuthService);
        walletConfigStore.ensureSeed();
        return service;
    }

    /**
     * 提供异常队列服务。
     *
     * @param walletExceptionStore 异常存储
     * @param auditStore 审计存储
     * @param adminAuthService 认证服务
     * @return 异常服务
     */
    @Bean
    @ConditionalOnBean({WalletExceptionStore.class, AdminAuditStore.class, AdminAuthService.class})
    public WalletExceptionService walletExceptionService(
            WalletExceptionStore walletExceptionStore, AdminAuditStore auditStore, AdminAuthService adminAuthService) {
        return new WalletExceptionService(walletExceptionStore, auditStore, adminAuthService);
    }
}
