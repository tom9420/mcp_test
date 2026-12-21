package com.gameapi.wallet;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DynamicTableNameInnerInterceptor;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import com.gameapi.shard.WalletShardContext;
import com.gameapi.wallet.entity.WalletAccountEntity;
import com.gameapi.wallet.entity.WalletPreferenceEntity;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/** 钱包路由数据源上的 MyBatis-Plus 会话。 表名由 DynamicTableNameInnerInterceptor 改写，XML 禁止使用 ${}。 */
@Configuration
@ConditionalOnProperty(prefix = "game.wallet.primary0", name = "jdbc-url")
@MapperScan(basePackages = "com.gameapi.wallet.mapper", sqlSessionFactoryRef = "walletSqlSessionFactory")
public class WalletMybatisConfiguration {

    /** TABLE_ACCOUNT。 */
    private static final String TABLE_ACCOUNT = WalletAccountEntity.TABLE_NAME;

    /** TABLE_PREFERENCE。 */
    private static final String TABLE_PREFERENCE = WalletPreferenceEntity.TABLE_NAME;

    /** 会话工厂创建失败。 */
    private static final String FACTORY_FAILED = "wallet sql session factory failed";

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
            if (TABLE_ACCOUNT.equalsIgnoreCase(tableName) || TABLE_PREFERENCE.equalsIgnoreCase(tableName)) {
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
        return openSessionFactory(factory);
    }

    private static SqlSessionFactory openSessionFactory(MybatisSqlSessionFactoryBean factory) {
        try {
            Method getObject = factory.getClass().getMethod("getObject");
            Object created = getObject.invoke(factory);
            if (!(created instanceof SqlSessionFactory sessionFactory)) {
                throw new IllegalStateException("wallet sql session factory missing");
            }
            return sessionFactory;
        } catch (InvocationTargetException ex) {
            throw new IllegalStateException(FACTORY_FAILED, ex.getCause());
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(FACTORY_FAILED, ex);
        }
    }
}
