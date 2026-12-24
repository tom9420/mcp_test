package com.gameapi.boot.api.config;

import com.gameapi.boot.api.service.UserProfileApiService;
import com.gameapi.user.service.UserProfileQueryService;
import com.gameapi.wallet.service.KycHardCheck;
import com.gameapi.wallet.service.WalletService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 装配个人中心编排服务。 */
@Configuration
public class UserProfileBootConfiguration {

    /**
     * 提供个人中心编排服务。
     *
     * @param profileQueryService 用户资料查询
     * @param walletService 钱包服务
     * @param kycHardCheck KYC 展示状态
     * @return 编排服务
     */
    @Bean
    public UserProfileApiService userProfileApiService(
            UserProfileQueryService profileQueryService, WalletService walletService, KycHardCheck kycHardCheck) {
        return new UserProfileApiService(profileQueryService, walletService, kycHardCheck);
    }
}
