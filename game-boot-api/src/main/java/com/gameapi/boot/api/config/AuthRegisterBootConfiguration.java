package com.gameapi.boot.api.config;

import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.boot.api.service.AuthRegisterService;
import com.gameapi.user.service.RegisterService;
import com.gameapi.wallet.service.WalletService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 装配公开注册编排服务。 */
@Configuration
public class AuthRegisterBootConfiguration {

    /**
     * 提供注册编排服务。
     *
     * @param registerService 用户注册
     * @param authConfigService 已发布配置
     * @param walletService 钱包开户
     * @return 编排服务
     */
    @Bean
    public AuthRegisterService authRegisterService(
            RegisterService registerService, AuthConfigService authConfigService, WalletService walletService) {
        return new AuthRegisterService(registerService, authConfigService, walletService);
    }
}
