package com.gameapi.shard;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;

/** 按统一参数创建 Hikari 数据源。 */
public final class HikariDataSources {

    private HikariDataSources() {
        // 禁止实例化。
    }

    /**
     * 创建连接池数据源。
     *
     * @param settings 连接池参数
     * @return 数据源
     */
    public static DataSource create(HikariPoolSettings settings) {
        HikariConfig config = new HikariConfig();
        config.setPoolName(settings.getPoolName());
        config.setJdbcUrl(settings.getJdbcUrl());
        config.setUsername(settings.getUsername());
        config.setPassword(settings.getPassword());
        config.setMaximumPoolSize(settings.getMaximumPoolSize());
        config.setConnectionTimeout(settings.getConnectionTimeoutMs());
        config.setAutoCommit(true);
        config.setInitializationFailTimeout(settings.getConnectionTimeoutMs());
        return new HikariDataSource(config);
    }
}
