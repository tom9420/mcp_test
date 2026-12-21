package com.gameapi.shard;

import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 用户库数据源与事务装配。 */
@Configuration
@EnableConfigurationProperties(UserDataSourceProperties.class)
public class UserDataSourceConfiguration {

    /** JDBC URL 配置名。 */
    private static final String JDBC_URL_PROPERTY = "jdbc-url";

    /** 用户库配置前缀。 */
    private static final String USER_DB_PREFIX = UserDataSourceProperties.PREFIX;

    /** 用户库连接池名称。 */
    private static final String USER_POOL_NAME = "user-db";

    /**
     * 创建用户库数据源。
     *
     * @param properties 用户库配置
     * @return 用户库数据源
     */
    @Bean
    @ConditionalOnProperty(prefix = USER_DB_PREFIX, name = JDBC_URL_PROPERTY)
    public DataSource userDataSource(UserDataSourceProperties properties) {
        return HikariDataSources.create(HikariPoolSettings.builder()
                .poolName(USER_POOL_NAME)
                .jdbcUrl(properties.getJdbcUrl())
                .username(properties.getUsername())
                .password(properties.getPassword())
                .maximumPoolSize(properties.getMaximumPoolSize())
                .connectionTimeoutMs(properties.getConnectionTimeoutMs())
                .build());
    }

    /**
     * 创建用户库事务管理器。
     *
     * @param userDataSource 用户库数据源
     * @return 事务管理器
     */
    @Bean
    @ConditionalOnProperty(prefix = USER_DB_PREFIX, name = JDBC_URL_PROPERTY)
    public PlatformTransactionManager userTxManager(@Qualifier("userDataSource") DataSource userDataSource) {
        return new DataSourceTransactionManager(userDataSource);
    }

    /**
     * 创建用户库事务模板。
     *
     * @param userTxManager 用户库事务管理器
     * @return 事务模板
     */
    @Bean
    @ConditionalOnProperty(prefix = USER_DB_PREFIX, name = JDBC_URL_PROPERTY)
    public TransactionTemplate userTransactionTemplate(
            @Qualifier("userTxManager") PlatformTransactionManager userTxManager) {
        return new TransactionTemplate(userTxManager);
    }
}
