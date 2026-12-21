package com.gameapi.wallet;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DynamicTableNameInnerInterceptor;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import com.gameapi.shard.WalletShardContext;
import com.gameapi.wallet.entity.WalletAccountEntity;
import com.gameapi.wallet.entity.WalletPreferenceEntity;
import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * Wallet MyBatis-Plus session on the routing datasource.
 * Table names are rewritten by DynamicTableNameInnerInterceptor; XML must not use ${}.
 */
@Configuration
@ConditionalOnProperty(prefix = "game.wallet.primary0", name = "jdbc-url")
@MapperScan(basePackages = "com.gameapi.wallet.mapper", sqlSessionFactoryRef = "walletSqlSessionFactory")
public class WalletMybatisConfiguration {

    private static final String TABLE_ACCOUNT = WalletAccountEntity.TABLE_NAME;
    private static final String TABLE_PREFERENCE = WalletPreferenceEntity.TABLE_NAME;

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
