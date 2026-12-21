package com.gameapi.wallet;

import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires wallet store and KYC hard-check switch.
 */
@Configuration
public class WalletModuleConfiguration {

    @Bean
    public KycHardCheck kycHardCheck(
            @Value("${game.kyc.hard-check-enabled:false}") boolean enabled) {
        return new KycHardCheck(enabled);
    }

    @Bean
    @ConditionalOnProperty(prefix = "game.wallet", name = "store", havingValue = "memory")
    public WalletStore inMemoryWalletStore() {
        return new InMemoryWalletStore();
    }

    @Bean
    @ConditionalOnBean(name = {"walletPrimary0", "walletPrimary1"})
    @ConditionalOnProperty(prefix = "game.wallet", name = "store", havingValue = "jdbc", matchIfMissing = true)
    public WalletStore jdbcWalletStore(
            @Qualifier("walletPrimary0") DataSource walletPrimary0,
            @Qualifier("walletPrimary1") DataSource walletPrimary1) {
        return new JdbcWalletStore(walletPrimary0, walletPrimary1);
    }

    @Bean
    @ConditionalOnMissingBean(WalletStore.class)
    public WalletStore fallbackMemoryWalletStore() {
        return new InMemoryWalletStore();
    }

    @Bean
    public WalletService walletService(WalletStore walletStore, KycHardCheck kycHardCheck) {
        return new WalletService(walletStore, kycHardCheck);
    }
}
