package com.gameapi.shard.config;

import com.gameapi.shard.datasource.CatalogGuardDataSource;
import com.gameapi.shard.datasource.HikariDataSources;
import com.gameapi.shard.routing.PhysicalShardMapping;
import com.gameapi.shard.routing.WalletRoutingDataSource;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

/** 钱包物理数据源、路由与事务装配。 */
@Configuration
@EnableConfigurationProperties(WalletDataSourceProperties.class)
public class WalletDataSourceConfiguration {

    private static final String JDBC_URL_PROPERTY = "jdbc-url";
    private static final String WALLET_PRIMARY1_PREFIX = "game.wallet.primary1";
    private static final String WALLET_PRIMARY0_BEAN = "walletPrimary0";
    private static final String WALLET_PRIMARY1_BEAN = "walletPrimary1";

    /**
     * 创建钱包主库 0 数据源。
     *
     * @param properties 钱包数据源配置
     * @return 受目录保护的数据源
     */
    @Bean
    @ConditionalOnProperty(prefix = WalletDataSourceProperties.PRIMARY0_PREFIX, name = JDBC_URL_PROPERTY)
    public DataSource walletPrimary0(WalletDataSourceProperties properties) {
        return guardedWalletDataSource(PhysicalShardMapping.PRIMARY_0, properties.getPrimary0(), properties);
    }

    /**
     * 创建钱包主库 1 数据源。
     *
     * @param properties 钱包数据源配置
     * @return 受目录保护的数据源
     */
    @Bean
    @ConditionalOnProperty(prefix = WALLET_PRIMARY1_PREFIX, name = JDBC_URL_PROPERTY)
    public DataSource walletPrimary1(WalletDataSourceProperties properties) {
        return guardedWalletDataSource(PhysicalShardMapping.PRIMARY_1, properties.getPrimary1(), properties);
    }

    /**
     * 创建按用户路由的钱包数据源。
     *
     * @param walletPrimary0 主库 0
     * @param walletPrimary1 主库 1
     * @return 路由数据源
     */
    @Bean
    @ConditionalOnProperty(prefix = WalletDataSourceProperties.PRIMARY0_PREFIX, name = JDBC_URL_PROPERTY)
    public DataSource walletRoutingDataSource(
            @Qualifier(WALLET_PRIMARY0_BEAN) DataSource walletPrimary0,
            @Qualifier(WALLET_PRIMARY1_BEAN) DataSource walletPrimary1) {
        WalletRoutingDataSource routing = new WalletRoutingDataSource();
        routing.setTargetDataSources(
                Map.of(PhysicalShardMapping.PRIMARY_0, walletPrimary0, PhysicalShardMapping.PRIMARY_1, walletPrimary1));
        routing.setDefaultTargetDataSource(walletPrimary0);
        routing.afterPropertiesSet();
        return routing;
    }

    /**
     * 创建钱包路由事务管理器。
     *
     * @param walletRoutingDataSource 路由数据源
     * @return 事务管理器
     */
    @Bean
    @ConditionalOnProperty(prefix = WalletDataSourceProperties.PRIMARY0_PREFIX, name = JDBC_URL_PROPERTY)
    public PlatformTransactionManager walletRoutingTx(
            @Qualifier("walletRoutingDataSource") DataSource walletRoutingDataSource) {
        return new DataSourceTransactionManager(walletRoutingDataSource);
    }

    private static DataSource guardedWalletDataSource(
            String poolName, WalletDataSourceProperties.Physical physical, WalletDataSourceProperties properties) {
        return new CatalogGuardDataSource(HikariDataSources.create(poolName, physical, properties));
    }
}
