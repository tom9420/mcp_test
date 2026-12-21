package com.gameapi.shard;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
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
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Separates user-db and wallet physical datasources. Does not implement registration or debit.
 */
@Configuration
@EnableConfigurationProperties({WalletDataSourceProperties.class, UserDataSourceProperties.class})
public class ShardDataSourceConfiguration {

    private static final String JDBC_URL_PROPERTY = "jdbc-url";
    private static final String USER_DB_PREFIX = UserDataSourceProperties.PREFIX;
    private static final String WALLET_PRIMARY0_PREFIX = "game.wallet.primary0";
    private static final String WALLET_PRIMARY1_PREFIX = "game.wallet.primary1";
    private static final String WALLET_PRIMARY0_BEAN = "walletPrimary0";
    private static final String WALLET_PRIMARY1_BEAN = "walletPrimary1";

    @Bean
    @ConditionalOnProperty(prefix = USER_DB_PREFIX, name = JDBC_URL_PROPERTY)
    public DataSource userDataSource(UserDataSourceProperties properties) {
        return hikari("user-db", properties.getJdbcUrl(), properties.getUsername(),
                properties.getPassword(), properties.getMaximumPoolSize(), properties.getConnectionTimeoutMs());
    }

    @Bean
    @ConditionalOnProperty(prefix = USER_DB_PREFIX, name = JDBC_URL_PROPERTY)
    public PlatformTransactionManager userTxManager(@Qualifier("userDataSource") DataSource userDataSource) {
        return new DataSourceTransactionManager(userDataSource);
    }

    @Bean
    @ConditionalOnProperty(prefix = USER_DB_PREFIX, name = JDBC_URL_PROPERTY)
    public TransactionTemplate userTransactionTemplate(
            @Qualifier("userTxManager") PlatformTransactionManager userTxManager) {
        return new TransactionTemplate(userTxManager);
    }

    @Bean
    @ConditionalOnProperty(prefix = WALLET_PRIMARY0_PREFIX, name = JDBC_URL_PROPERTY)
    public DataSource walletPrimary0(WalletDataSourceProperties properties) {
        WalletDataSourceProperties.Physical physical = properties.getPrimary0();
        DataSource raw = hikari(PhysicalShardMapping.PRIMARY_0, physical.getJdbcUrl(),
                physical.getUsername(), physical.getPassword(),
                properties.getMaximumPoolSize(), properties.getConnectionTimeoutMs());
        return new CatalogGuardDataSource(raw);
    }

    @Bean
    @ConditionalOnProperty(prefix = WALLET_PRIMARY1_PREFIX, name = JDBC_URL_PROPERTY)
    public DataSource walletPrimary1(WalletDataSourceProperties properties) {
        WalletDataSourceProperties.Physical physical = properties.getPrimary1();
        DataSource raw = hikari(PhysicalShardMapping.PRIMARY_1, physical.getJdbcUrl(),
                physical.getUsername(), physical.getPassword(),
                properties.getMaximumPoolSize(), properties.getConnectionTimeoutMs());
        return new CatalogGuardDataSource(raw);
    }

    @Bean
    @ConditionalOnProperty(prefix = WALLET_PRIMARY0_PREFIX, name = JDBC_URL_PROPERTY)
    public PlatformTransactionManager walletPrimary0Tx(
            @Qualifier(WALLET_PRIMARY0_BEAN) DataSource walletPrimary0) {
        return new DataSourceTransactionManager(walletPrimary0);
    }

    @Bean
    @ConditionalOnProperty(prefix = WALLET_PRIMARY1_PREFIX, name = JDBC_URL_PROPERTY)
    public PlatformTransactionManager walletPrimary1Tx(
            @Qualifier(WALLET_PRIMARY1_BEAN) DataSource walletPrimary1) {
        return new DataSourceTransactionManager(walletPrimary1);
    }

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

    @Bean
    @ConditionalOnProperty(prefix = WALLET_PRIMARY0_PREFIX, name = JDBC_URL_PROPERTY)
    public PlatformTransactionManager walletRoutingTx(
            @Qualifier("walletRoutingDataSource") DataSource walletRoutingDataSource) {
        return new DataSourceTransactionManager(walletRoutingDataSource);
    }

    private static DataSource hikari(String poolName, String jdbcUrl, String username,
            String password, int maximumPoolSize, long connectionTimeoutMs) {
        HikariConfig config = new HikariConfig();
        config.setPoolName(poolName);
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(maximumPoolSize);
        config.setConnectionTimeout(connectionTimeoutMs);
        config.setAutoCommit(true);
        config.setInitializationFailTimeout(connectionTimeoutMs);
        return new HikariDataSource(config);
    }
}
