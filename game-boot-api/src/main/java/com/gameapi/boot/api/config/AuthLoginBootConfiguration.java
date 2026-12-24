package com.gameapi.boot.api.config;

import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.boot.api.service.AuthLoginService;
import com.gameapi.user.service.CodeLoginService;
import com.gameapi.user.service.OauthLoginService;
import com.gameapi.user.service.PasswordLoginService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 装配公开登录编排服务。 */
@Configuration
public class AuthLoginBootConfiguration {

    /**
     * 提供登录编排服务。
     *
     * @param codeLoginService 验证码登录
     * @param passwordLoginService 密码登录
     * @param oauthLoginService 第三方登录
     * @param authConfigService 已发布配置
     * @return 编排服务
     */
    @Bean
    public AuthLoginService authLoginService(
            CodeLoginService codeLoginService,
            PasswordLoginService passwordLoginService,
            OauthLoginService oauthLoginService,
            AuthConfigService authConfigService) {
        return new AuthLoginService(codeLoginService, passwordLoginService, oauthLoginService, authConfigService);
    }
}
