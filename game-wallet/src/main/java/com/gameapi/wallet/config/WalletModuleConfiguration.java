package com.gameapi.wallet.config;

import com.gameapi.shard.config.WalletDataSourceProperties;
import com.gameapi.wallet.mapper.WalletAccountMapper;
import com.gameapi.wallet.mapper.WalletPreferenceMapper;
import com.gameapi.wallet.mapper.WalletSummaryMapper;
import com.gameapi.wallet.service.EmptyGameCatalogLookup;
import com.gameapi.wallet.service.GameCatalogLookup;
import com.gameapi.wallet.service.KycHardCheck;
import com.gameapi.wallet.service.PlusWalletFundsStore;
import com.gameapi.wallet.service.PlusWalletQueryStore;
import com.gameapi.wallet.service.PlusWalletStore;
import com.gameapi.wallet.service.WalletFundsService;
import com.gameapi.wallet.service.WalletFundsStore;
import com.gameapi.wallet.service.WalletIdGenerator;
import com.gameapi.wallet.service.WalletQueryService;
import com.gameapi.wallet.service.WalletQueryStore;
import com.gameapi.wallet.service.WalletService;
import com.gameapi.wallet.service.WalletStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/** 装配钱包存储与 KYC 展示状态。 */
@Configuration
public class WalletModuleConfiguration {

    private static final String STORE_JDBC = "jdbc";
    private static final String STORE_MYSQL = "mysql";
    private static final String WALLET_ROUTING_TX = "walletRoutingTx";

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
            @Qualifier(WALLET_ROUTING_TX) PlatformTransactionManager walletRoutingTx) {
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

    /**
     * 提供钱包 ID 生成器。
     *
     * @param workerId 工作节点编号
     * @return ID 生成器
     */
    @Bean
    public WalletIdGenerator walletIdGenerator(@Value("${game.user.id-worker-id}") String workerId) {
        return new WalletIdGenerator(parseWorkerId(workerId));
    }

    /**
     * 在钱包主库存在时创建资金存储。
     *
     * @param accountMapper 账户 Mapper
     * @param preferenceMapper 偏好与幂等 Mapper
     * @param summaryMapper 摘要与流水 Mapper
     * @param walletRoutingTx 路由事务
     * @param walletIdGenerator ID 生成器
     * @return 资金存储
     */
    @Bean
    @ConditionalOnProperty(prefix = WalletDataSourceProperties.PRIMARY0_PREFIX, name = "jdbc-url")
    public WalletFundsStore walletFundsStore(
            WalletAccountMapper accountMapper,
            WalletPreferenceMapper preferenceMapper,
            WalletSummaryMapper summaryMapper,
            @Qualifier(WALLET_ROUTING_TX) PlatformTransactionManager walletRoutingTx,
            WalletIdGenerator walletIdGenerator) {
        return new PlusWalletFundsStore(
                accountMapper, preferenceMapper, summaryMapper, walletRoutingTx, walletIdGenerator);
    }

    /**
     * 提供资金服务。
     *
     * @param walletFundsStore 资金存储
     * @return 资金服务
     */
    @Bean
    @ConditionalOnBean(WalletFundsStore.class)
    public WalletFundsService walletFundsService(WalletFundsStore walletFundsStore) {
        return new WalletFundsService(walletFundsStore);
    }

    /**
     * 在钱包主库存在时创建只读查询存储。
     *
     * @param summaryMapper 摘要与流水 Mapper
     * @return 查询存储
     */
    @Bean
    @ConditionalOnProperty(prefix = WalletDataSourceProperties.PRIMARY0_PREFIX, name = "jdbc-url")
    public WalletQueryStore walletQueryStore(WalletSummaryMapper summaryMapper) {
        return new PlusWalletQueryStore(summaryMapper);
    }

    /**
     * 配置库目录查询缺省为空实现，由启动模块在配置库可用时覆盖。
     *
     * @return 空目录查询
     */
    @Bean
    @ConditionalOnMissingBean(GameCatalogLookup.class)
    public GameCatalogLookup emptyGameCatalogLookup() {
        return new EmptyGameCatalogLookup();
    }

    /**
     * 提供只读查询服务。
     *
     * @param walletQueryStore 查询存储
     * @param catalogLookup 游戏目录
     * @return 查询服务
     */
    @Bean
    @ConditionalOnBean(WalletQueryStore.class)
    public WalletQueryService walletQueryService(WalletQueryStore walletQueryStore, GameCatalogLookup catalogLookup) {
        return new WalletQueryService(walletQueryStore, catalogLookup);
    }

    private static long parseWorkerId(String workerId) {
        if (workerId == null || workerId.isBlank()) {
            throw new IllegalStateException("game.user.id-worker-id is required");
        }
        try {
            return Long.parseLong(workerId.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalStateException("game.user.id-worker-id must be an integer", ex);
        }
    }
}
