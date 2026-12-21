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

/** 装配钱包存储与 KYC 硬校验开关。 */
@Configuration
public class WalletModuleConfiguration {

    /** STORE_MEMORY。 */
    private static final String STORE_MEMORY = "memory";

    /** STORE_JDBC。 */
    private static final String STORE_JDBC = "jdbc";

    /** STORE_MYSQL。 */
    private static final String STORE_MYSQL = "mysql";

    /**
     * 提供 KYC 硬校验开关。
     *
     * @param enabled 是否启用
     * @return KYC 开关
     */
    @Bean
    public KycHardCheck kycHardCheck(@Value("${game.kyc.hard-check-enabled:false}") boolean enabled) {
        return new KycHardCheck(enabled);
    }

    /**
     * 聚合钱包持久化依赖。
     *
     * @param accountMapper 账户 Mapper
     * @param preferenceMapper 偏好 Mapper
     * @param summaryMapper 摘要 Mapper
     * @param walletRoutingTx 路由事务管理器
     * @return 持久化支持对象
     */
    @Bean
    public WalletPersistenceSupport walletPersistenceSupport(
            ObjectProvider<WalletAccountMapper> accountMapper,
            ObjectProvider<WalletPreferenceMapper> preferenceMapper,
            ObjectProvider<WalletSummaryMapper> summaryMapper,
            @Qualifier("walletRoutingTx") ObjectProvider<PlatformTransactionManager> walletRoutingTx) {
        return new WalletPersistenceSupport(accountMapper, preferenceMapper, summaryMapper, walletRoutingTx);
    }

    /**
     * 按配置选择内存或 JDBC 钱包存储。
     *
     * @param store 存储类型
     * @param allowMemoryStore 是否允许内存存储
     * @param persistenceSupport 持久化依赖
     * @return 钱包存储
     */
    @Bean
    public WalletStore walletStore(
            @Value("${game.wallet.store:jdbc}") String store,
            @Value("${game.runtime.allow-memory-store:false}") boolean allowMemoryStore,
            WalletPersistenceSupport persistenceSupport) {
        if (STORE_MEMORY.equals(store)) {
            if (!allowMemoryStore) {
                throw new IllegalStateException("memory wallet store is forbidden outside tests");
            }
            return new InMemoryWalletStore();
        }
        if (!STORE_JDBC.equals(store) && !STORE_MYSQL.equals(store)) {
            throw new IllegalStateException("game.wallet.store must be mysql, jdbc or memory");
        }
        return persistenceSupport.jdbcStore();
    }

    /**
     * 提供钱包服务。
     *
     * @param walletStore 钱包存储
     * @param kycHardCheck KYC 开关
     * @return 钱包服务
     */
    @Bean
    public WalletService walletService(WalletStore walletStore, KycHardCheck kycHardCheck) {
        return new WalletService(walletStore, kycHardCheck);
    }
}
