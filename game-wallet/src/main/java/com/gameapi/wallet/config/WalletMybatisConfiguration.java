package com.gameapi.wallet.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DynamicTableNameInnerInterceptor;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import com.gameapi.shard.config.WalletDataSourceProperties;
import com.gameapi.shard.context.WalletShardContext;
import com.gameapi.wallet.model.entity.WalletAccountEntity;
import com.gameapi.wallet.model.entity.WalletIdempotentEntity;
import com.gameapi.wallet.model.entity.WalletLedgerEntity;
import com.gameapi.wallet.model.entity.WalletPreferenceEntity;
import java.io.IOException;
import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.util.function.ThrowingSupplier;

/** 钱包路由数据源上的 MyBatis-Plus 会话。表名由 DynamicTableNameInnerInterceptor 改写，XML 禁止使用 ${}。 */
@Configuration
@ConditionalOnProperty(prefix = WalletDataSourceProperties.PRIMARY0_PREFIX, name = "jdbc-url")
@MapperScan(
        basePackages = {"com.gameapi.wallet.mapper", "com.gameapi.wallet.freeze.mapper"},
        sqlSessionFactoryRef = "walletSqlSessionFactory")
public class WalletMybatisConfiguration {

    private static final String TABLE_ACCOUNT = WalletAccountEntity.TABLE_NAME;
    private static final String TABLE_PREFERENCE = WalletPreferenceEntity.TABLE_NAME;
    private static final String TABLE_LEDGER = WalletLedgerEntity.TABLE_NAME;
    private static final String TABLE_IDEMPOTENT = WalletIdempotentEntity.TABLE_NAME;
    private static final String TABLE_VENDOR_TX = "vendor_tx_order";
    private static final String TABLE_GAME_SETTLE = "game_settle_order";

    /**
     * 创建钱包 SqlSessionFactory。
     *
     * @param walletRoutingDataSource 路由数据源
     * @return SqlSessionFactory
     */
    @Bean
    public SqlSessionFactory walletSqlSessionFactory(
            @Qualifier("walletRoutingDataSource") DataSource walletRoutingDataSource) {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new DynamicTableNameInnerInterceptor((sql, tableName) -> {
            if (shardTable(tableName)) {
                return WalletShardContext.logicalDb() + "." + tableName;
            }
            return tableName;
        }));
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(walletRoutingDataSource);
        factory.setPlugins(interceptor);
        try {
            factory.setMapperLocations(
                    new PathMatchingResourcePatternResolver().getResources("classpath*:mapper/wallet/**/*.xml"));
        } catch (IOException ex) {
            throw new IllegalStateException("wallet mapper locations failed", ex);
        }
        SqlSessionFactory sessionFactory = ThrowingSupplier.of(factory::getObject)
                .get((message, ex) -> new IllegalStateException("wallet sql session factory failed", ex));
        if (sessionFactory == null) {
            throw new IllegalStateException("wallet sql session factory missing");
        }
        return sessionFactory;
    }

    private static boolean shardTable(String tableName) {
        return TABLE_ACCOUNT.equalsIgnoreCase(tableName)
                || TABLE_PREFERENCE.equalsIgnoreCase(tableName)
                || TABLE_LEDGER.equalsIgnoreCase(tableName)
                || TABLE_IDEMPOTENT.equalsIgnoreCase(tableName)
                || TABLE_VENDOR_TX.equalsIgnoreCase(tableName)
                || TABLE_GAME_SETTLE.equalsIgnoreCase(tableName);
    }
}
