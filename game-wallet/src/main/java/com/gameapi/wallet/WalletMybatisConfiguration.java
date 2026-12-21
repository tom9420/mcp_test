package com.gameapi.wallet;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DynamicTableNameInnerInterceptor;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import com.gameapi.shard.WalletShardContext;
import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * Wallet MyBatis-Plus session on the routing datasource.
 * Table names are rewritten by DynamicTableNameInnerInterceptor; XML must not use ${}.
 */
@Configuration
@ConditionalOnBean(name = "walletRoutingDataSource")
@MapperScan(basePackages = "com.gameapi.wallet.mapper", sqlSessionFactoryRef = "walletSqlSessionFactory")
public class WalletMybatisConfiguration {

    private static final String TABLE_ACCOUNT = "wallet_account";
    private static final String TABLE_PREFERENCE = "wallet_preference";

    @Bean
    public SqlSessionFactory walletSqlSessionFactory(
            @Qualifier("walletRoutingDataSource") DataSource walletRoutingDataSource) throws Exception {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new DynamicTableNameInnerInterceptor((sql, tableName) -> {
            if (TABLE_ACCOUNT.equalsIgnoreCase(tableName) || TABLE_PREFERENCE.equalsIgnoreCase(tableName)) {
                return WalletShardContext.logicalDb() + "." + tableName;
            }
            return tableName;
        }));
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(walletRoutingDataSource);
        factory.setPlugins(interceptor);
        factory.setMapperLocations(new PathMatchingResourcePatternResolver()
                .getResources("classpath*:mapper/wallet/**/*.xml"));
        return factory.getObject();
    }
}
