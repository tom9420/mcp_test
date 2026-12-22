package com.gameapi.wallet.config;

import com.gameapi.shard.config.WalletDataSourceProperties;
import com.gameapi.wallet.mapper.WalletAccountMapper;
import com.gameapi.wallet.mapper.WalletPreferenceMapper;
import com.gameapi.wallet.mapper.WalletSummaryMapper;
import com.gameapi.wallet.service.KycHardCheck;
import com.gameapi.wallet.service.PlusWalletStore;
import com.gameapi.wallet.service.WalletService;
import com.gameapi.wallet.service.WalletStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/** 装配钱包存储与 KYC 展示状态。 */
@Configuration
public class WalletModuleConfiguration {

    private static final String STORE_JDBC = "jdbc";
    private static final String STORE_MYSQL = "mysql";

    /**
     * 提供 KYC 展示状态。
     *
     * @return KYC 状态
     */
    @Bean
    public KycHardCheck kycHardCheck() {
        return new KycHardCheck();
    }

    /**
     * 在钱包主库 0 数据源存在时创建 JDBC 钱包存储。
     *
     * @param store 存储类型
     * @param accountMapper 账户 Mapper
     * @param preferenceMapper 偏好 Mapper
     * @param summaryMapper 摘要 Mapper
     * @param walletRoutingTx 路由事务管理器
     * @return 钱包存储
     */
    @Bean
    @ConditionalOnProperty(prefix = WalletDataSourceProperties.PRIMARY0_PREFIX, name = "jdbc-url")
    public WalletStore walletStore(
            @Value("${game.wallet.store:jdbc}") String store,
            WalletAccountMapper accountMapper,
            WalletPreferenceMapper preferenceMapper,
            WalletSummaryMapper summaryMapper,
            @Qualifier("walletRoutingTx") PlatformTransactionManager walletRoutingTx) {
        if (!STORE_JDBC.equals(store) && !STORE_MYSQL.equals(store)) {
            throw new IllegalStateException("game.wallet.store must be mysql or jdbc");
        }
        return new PlusWalletStore(accountMapper, preferenceMapper, summaryMapper, walletRoutingTx);
    }

    /**
     * 提供钱包服务。
     *
     * @param walletStore 钱包存储
     * @param kycHardCheck KYC 状态
     * @return 钱包服务
     */
    @Bean
    @ConditionalOnBean(WalletStore.class)
    public WalletService walletService(WalletStore walletStore, KycHardCheck kycHardCheck) {
        return new WalletService(walletStore, kycHardCheck);
    }
}
