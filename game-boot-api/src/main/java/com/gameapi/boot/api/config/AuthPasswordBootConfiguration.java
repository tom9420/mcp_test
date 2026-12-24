package com.gameapi.boot.api.config;

import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.boot.api.service.AuthPasswordService;
import com.gameapi.user.service.EmailPasswordSetService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 装配设密与找回编排服务。 */
@Configuration
public class AuthPasswordBootConfiguration {

    /**
     * 提供设密编排服务。
     *
     * @param emailPasswordSetService 设密服务
     * @param authConfigService 已发布配置
     * @return 编排服务
     */
    @Bean
    public AuthPasswordService authPasswordService(
            EmailPasswordSetService emailPasswordSetService, AuthConfigService authConfigService) {
        return new AuthPasswordService(emailPasswordSetService, authConfigService);
    }
}
