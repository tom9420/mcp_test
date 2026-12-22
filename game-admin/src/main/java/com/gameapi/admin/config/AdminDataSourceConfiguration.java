package com.gameapi.admin.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 后台库数据源与事务装配。 */
@Configuration
@EnableConfigurationProperties(AdminDataSourceProperties.class)
public class AdminDataSourceConfiguration {

    /** JDBC URL 配置名。 */
    private static final String JDBC_URL_PROPERTY = "jdbc-url";

    /** 连接池名称。 */
    private static final String POOL_NAME = "admin-db";

    /** 后台库数据源 Bean 名。 */
    public static final String DATA_SOURCE_BEAN = "adminDataSource";

    /**
     * 创建后台库数据源。
     *
     * @param properties 后台库配置
     * @return 数据源
     */
    @Bean(name = DATA_SOURCE_BEAN)
    @ConditionalOnProperty(prefix = AdminDataSourceProperties.PREFIX, name = JDBC_URL_PROPERTY)
    public DataSource adminDataSource(AdminDataSourceProperties properties) {
        HikariConfig config = new HikariConfig();
        config.setPoolName(POOL_NAME);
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
     * 创建后台库事务管理器。
     *
     * @param adminDataSource 后台库数据源
     * @return 事务管理器
     */
    @Bean
    @ConditionalOnProperty(prefix = AdminDataSourceProperties.PREFIX, name = JDBC_URL_PROPERTY)
    public PlatformTransactionManager adminTxManager(@Qualifier(DATA_SOURCE_BEAN) DataSource adminDataSource) {
        return new DataSourceTransactionManager(adminDataSource);
    }

    /**
     * 创建后台库事务模板。
     *
     * @param adminTxManager 事务管理器
     * @return 事务模板
     */
    @Bean
    @ConditionalOnProperty(prefix = AdminDataSourceProperties.PREFIX, name = JDBC_URL_PROPERTY)
    public TransactionTemplate adminTransactionTemplate(
            @Qualifier("adminTxManager") PlatformTransactionManager adminTxManager) {
        return new TransactionTemplate(adminTxManager);
    }
}
