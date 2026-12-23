package com.gameapi.boot.api.config;

import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.boot.api.service.AuthConfigVerifyCodeLimitSource;
import com.gameapi.user.service.VerifyCodeLimitSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 把已发布登录注册配置接到验证码频控读取。 */
@Configuration
public class VerifyCodeBootConfiguration {

    /**
     * 提供验证码频控读取源。
     *
     * @param authConfigService 配置服务
     * @return 频控读取源
     */
    @Bean
    public VerifyCodeLimitSource verifyCodeLimitSource(AuthConfigService authConfigService) {
        return new AuthConfigVerifyCodeLimitSource(authConfigService);
    }
}
