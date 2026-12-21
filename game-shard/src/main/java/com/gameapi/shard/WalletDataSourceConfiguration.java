package com.gameapi.shard;

import java.util.HashMap;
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

    /** JDBC URL 配置名。 */
    private static final String JDBC_URL_PROPERTY = "jdbc-url";

    /** 钱包主库 0 配置前缀。 */
    private static final String WALLET_PRIMARY0_PREFIX = "game.wallet.primary0";

    /** 钱包主库 1 配置前缀。 */
    private static final String WALLET_PRIMARY1_PREFIX = "game.wallet.primary1";

    /** 钱包主库 0 Bean 名。 */
    private static final String WALLET_PRIMARY0_BEAN = "walletPrimary0";

    /** 钱包主库 1 Bean 名。 */
    private static final String WALLET_PRIMARY1_BEAN = "walletPrimary1";

    /**
     * 创建钱包主库 0 数据源。
     *
     * @param properties 钱包数据源配置
     * @return 受目录保护的数据源
     */
    @Bean
    @ConditionalOnProperty(prefix = WALLET_PRIMARY0_PREFIX, name = JDBC_URL_PROPERTY)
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
     * 创建钱包主库 0 事务管理器。
     *
     * @param walletPrimary0 主库 0 数据源
     * @return 事务管理器
     */
    @Bean
    @ConditionalOnProperty(prefix = WALLET_PRIMARY0_PREFIX, name = JDBC_URL_PROPERTY)
    public PlatformTransactionManager walletPrimary0Tx(@Qualifier(WALLET_PRIMARY0_BEAN) DataSource walletPrimary0) {
        return new DataSourceTransactionManager(walletPrimary0);
    }

    /**
     * 创建钱包主库 1 事务管理器。
     *
     * @param walletPrimary1 主库 1 数据源
     * @return 事务管理器
     */
    @Bean
    @ConditionalOnProperty(prefix = WALLET_PRIMARY1_PREFIX, name = JDBC_URL_PROPERTY)
    public PlatformTransactionManager walletPrimary1Tx(@Qualifier(WALLET_PRIMARY1_BEAN) DataSource walletPrimary1) {
        return new DataSourceTransactionManager(walletPrimary1);
    }

    /**
     * 创建按用户路由的钱包数据源。
     *
     * @param walletPrimary0 主库 0
     * @param walletPrimary1 主库 1
     * @return 路由数据源
     */
    @Bean
    @ConditionalOnProperty(prefix = WALLET_PRIMARY0_PREFIX, name = JDBC_URL_PROPERTY)
    public DataSource walletRoutingDataSource(
            @Qualifier(WALLET_PRIMARY0_BEAN) DataSource walletPrimary0,
            @Qualifier(WALLET_PRIMARY1_BEAN) DataSource walletPrimary1) {
        WalletRoutingDataSource routing = new WalletRoutingDataSource();
        Map<Object, Object> targets = new HashMap<>();
        targets.put(PhysicalShardMapping.PRIMARY_0, walletPrimary0);
        targets.put(PhysicalShardMapping.PRIMARY_1, walletPrimary1);
        routing.setTargetDataSources(targets);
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
    @ConditionalOnProperty(prefix = WALLET_PRIMARY0_PREFIX, name = JDBC_URL_PROPERTY)
    public PlatformTransactionManager walletRoutingTx(
            @Qualifier("walletRoutingDataSource") DataSource walletRoutingDataSource) {
        return new DataSourceTransactionManager(walletRoutingDataSource);
    }

    private static DataSource guardedWalletDataSource(
            String poolName, WalletDataSourceProperties.Physical physical, WalletDataSourceProperties properties) {
        DataSource raw = HikariDataSources.create(HikariPoolSettings.builder()
                .poolName(poolName)
                .jdbcUrl(physical.getJdbcUrl())
                .username(physical.getUsername())
                .password(physical.getPassword())
                .maximumPoolSize(properties.getMaximumPoolSize())
                .connectionTimeoutMs(properties.getConnectionTimeoutMs())
                .build());
        return new CatalogGuardDataSource(raw);
    }
}
