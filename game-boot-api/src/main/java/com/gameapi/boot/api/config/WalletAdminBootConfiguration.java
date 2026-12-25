package com.gameapi.boot.api.config;

import com.gameapi.admin.service.AdminAuditStore;
import com.gameapi.admin.service.AdminAuthService;
import com.gameapi.admin.service.WalletAdjustStore;
import com.gameapi.boot.api.service.AdminWalletAdjustService;
import com.gameapi.user.service.SnowflakeIdGenerator;
import com.gameapi.wallet.service.WalletFundsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 装配后台调账编排。 */
@Configuration
public class WalletAdminBootConfiguration {

    /**
     * 提供人工调账编排服务。
     *
     * @param adjustStore 调账存储
     * @param walletFundsService 资金服务
     * @param auditStore 审计存储
     * @param adminAuthService 认证服务
     * @param snowflakeIdGenerator ID 生成器
     * @return 调账服务
     */
    @Bean
    public AdminWalletAdjustService adminWalletAdjustService(
            WalletAdjustStore adjustStore,
            WalletFundsService walletFundsService,
            AdminAuditStore auditStore,
            AdminAuthService adminAuthService,
            SnowflakeIdGenerator snowflakeIdGenerator) {
        return new AdminWalletAdjustService(
                adjustStore, walletFundsService, auditStore, adminAuthService, snowflakeIdGenerator);
    }
}
