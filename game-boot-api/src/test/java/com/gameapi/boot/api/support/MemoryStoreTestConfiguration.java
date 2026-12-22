package com.gameapi.boot.api.support;

import com.gameapi.user.service.UserStore;
import com.gameapi.wallet.service.WalletFundsStore;
import com.gameapi.wallet.service.WalletStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 无 MySQL 时为接口测试提供内存存储。 */
@Configuration
public class MemoryStoreTestConfiguration {

    /**
     * 提供测试用用户存储。
     *
     * @return 内存用户存储
     */
    @Bean
    @ConditionalOnMissingBean(UserStore.class)
    public UserStore memoryUserStore() {
        return new InMemoryUserStore();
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
    public WalletFundsStore memoryWalletFundsStore(WalletStore walletStore) {
        return new InMemoryWalletFundsStore(walletStore);
    }
}
