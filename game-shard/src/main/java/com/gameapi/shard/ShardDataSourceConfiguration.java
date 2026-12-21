package com.gameapi.shard;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Separates user-db and wallet physical datasources. Does not implement registration or debit.
 */
@Configuration
@EnableConfigurationProperties({WalletDataSourceProperties.class, UserDataSourceProperties.class})
public class ShardDataSourceConfiguration {

    private static final String JDBC_URL_PROPERTY = "jdbc-url";

    @Bean
    @ConditionalOnProperty(prefix = "game.user-db", name = JDBC_URL_PROPERTY)
    public DataSource userDataSource(UserDataSourceProperties properties) {
        return hikari("user-db", properties.getJdbcUrl(), properties.getUsername(),
                properties.getPassword(), properties.getMaximumPoolSize(), 3000L);
    }

    @Bean
    @ConditionalOnProperty(prefix = "game.wallet.primary0", name = JDBC_URL_PROPERTY)
    public DataSource walletPrimary0(WalletDataSourceProperties properties) {
        WalletDataSourceProperties.Physical physical = properties.getPrimary0();
        DataSource raw = hikari(PhysicalShardMapping.PRIMARY_0, physical.getJdbcUrl(),
                physical.getUsername(), physical.getPassword(),
                properties.getMaximumPoolSize(), properties.getConnectionTimeoutMs());
        return new CatalogGuardDataSource(raw);
    }

    @Bean
    @ConditionalOnProperty(prefix = "game.wallet.primary1", name = JDBC_URL_PROPERTY)
    public DataSource walletPrimary1(WalletDataSourceProperties properties) {
        WalletDataSourceProperties.Physical physical = properties.getPrimary1();
        DataSource raw = hikari(PhysicalShardMapping.PRIMARY_1, physical.getJdbcUrl(),
                physical.getUsername(), physical.getPassword(),
                properties.getMaximumPoolSize(), properties.getConnectionTimeoutMs());
        return new CatalogGuardDataSource(raw);
    }

    @Bean
    @ConditionalOnProperty(prefix = "game.wallet.primary0", name = JDBC_URL_PROPERTY)
    public PlatformTransactionManager walletPrimary0Tx(DataSource walletPrimary0) {
        return new DataSourceTransactionManager(walletPrimary0);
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
        // Allow the scaffold to boot before MySQL is provisioned.
        config.setInitializationFailTimeout(-1);
        return new HikariDataSource(config);
    }
}
