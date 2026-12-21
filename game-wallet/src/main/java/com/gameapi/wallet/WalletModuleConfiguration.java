package com.gameapi.wallet;

import com.gameapi.wallet.mapper.WalletAccountMapper;
import com.gameapi.wallet.mapper.WalletPreferenceMapper;
import com.gameapi.wallet.mapper.WalletSummaryMapper;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Wires wallet store and KYC hard-check switch.
 */
@Configuration
public class WalletModuleConfiguration {

    private static final String STORE_MEMORY = "memory";
    private static final String STORE_JDBC = "jdbc";
    private static final String STORE_MYSQL = "mysql";

    @Bean
    public KycHardCheck kycHardCheck(
            @Value("${game.kyc.hard-check-enabled:false}") boolean enabled) {
        return new KycHardCheck(enabled);
    }

    @Bean
    public WalletStore walletStore(
            @Value("${game.wallet.store:jdbc}") String store,
            @Value("${game.runtime.allow-memory-store:false}") boolean allowMemoryStore,
            ObjectProvider<WalletAccountMapper> accountMapper,
            ObjectProvider<WalletPreferenceMapper> preferenceMapper,
            ObjectProvider<WalletSummaryMapper> summaryMapper,
            @Qualifier("walletRoutingTx") ObjectProvider<PlatformTransactionManager> walletRoutingTx) {
        if (STORE_MEMORY.equals(store)) {
            if (!allowMemoryStore) {
                throw new IllegalStateException("memory wallet store is forbidden outside tests");
            }
            return new InMemoryWalletStore();
        }
        if (!STORE_JDBC.equals(store) && !STORE_MYSQL.equals(store)) {
            throw new IllegalStateException("game.wallet.store must be mysql, jdbc or memory");
        }
        WalletAccountMapper accounts = accountMapper.getIfAvailable();
        WalletPreferenceMapper preferences = preferenceMapper.getIfAvailable();
        WalletSummaryMapper summaries = summaryMapper.getIfAvailable();
        PlatformTransactionManager routingTx = walletRoutingTx.getIfAvailable();
        if (accounts == null || preferences == null || summaries == null || routingTx == null) {
            throw new IllegalStateException("jdbc wallet store requires wallet datasources and mappers");
        }
        return new PlusWalletStore(accounts, preferences, summaries, routingTx);
    }

    @Bean
    public WalletService walletService(WalletStore walletStore, KycHardCheck kycHardCheck) {
        return new WalletService(walletStore, kycHardCheck);
    }
}
