package com.gameapi.shard.datasource;

import com.gameapi.shard.config.UserDataSourceProperties;
import com.gameapi.shard.config.WalletDataSourceProperties;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;

/** 按统一参数创建 Hikari 数据源。 */
public final class HikariDataSources {

    /** 钱包库显式使用的读已提交隔离级别。 */
    static final String WALLET_ISOLATION = "TRANSACTION_READ_COMMITTED";

    private HikariDataSources() {
        // 禁止实例化。
    }

    /**
     * 创建用户库连接池。
     *
     * @param poolName 连接池名称
     * @param properties 用户库配置
     * @return 数据源
     */
    public static DataSource create(String poolName, UserDataSourceProperties properties) {
        HikariConfig config = new HikariConfig();
        config.setPoolName(poolName);
        config.setJdbcUrl(properties.getJdbcUrl());
        config.setUsername(properties.getUsername());
        config.setPassword(properties.getPassword());
        config.setMaximumPoolSize(properties.getMaximumPoolSize());
        config.setConnectionTimeout(properties.getConnectionTimeoutMs());
        config.setAutoCommit(true);
        config.setInitializationFailTimeout(properties.getConnectionTimeoutMs());
        return new HikariDataSource(config);
    }

    /**
     * 创建钱包物理库连接池。
     *
     * @param poolName 连接池名称
     * @param physical 物理库连接信息
     * @param properties 钱包数据源配置
     * @return 数据源
     */
    public static DataSource create(
            String poolName, WalletDataSourceProperties.Physical physical, WalletDataSourceProperties properties) {
        HikariConfig config = new HikariConfig();
        config.setPoolName(poolName);
        config.setJdbcUrl(physical.getJdbcUrl());
        config.setUsername(physical.getUsername());
        config.setPassword(physical.getPassword());
        config.setMaximumPoolSize(properties.getMaximumPoolSize());
        config.setConnectionTimeout(properties.getConnectionTimeoutMs());
        config.setAutoCommit(true);
        config.setInitializationFailTimeout(properties.getConnectionTimeoutMs());
        config.setTransactionIsolation(WALLET_ISOLATION);
        return new HikariDataSource(config);
    }
}
