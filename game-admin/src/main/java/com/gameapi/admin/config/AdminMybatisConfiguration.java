package com.gameapi.admin.config;

import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.function.ThrowingSupplier;

/** 后台库 MyBatis-Plus 会话。 */
@Configuration
@ConditionalOnProperty(prefix = AdminDataSourceProperties.PREFIX, name = "jdbc-url")
@MapperScan(basePackages = "com.gameapi.admin.mapper", sqlSessionFactoryRef = "adminSqlSessionFactory")
public class AdminMybatisConfiguration {

    /**
     * 创建后台库 SqlSessionFactory。
     *
     * @param adminDataSource 后台库数据源
     * @return SqlSessionFactory
     */
    @Bean
    public SqlSessionFactory adminSqlSessionFactory(
            @Qualifier(AdminDataSourceConfiguration.DATA_SOURCE_BEAN) DataSource adminDataSource) {
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(adminDataSource);
        SqlSessionFactory sessionFactory = ThrowingSupplier.of(factory::getObject)
                .get((message, ex) -> new IllegalStateException("admin sql session factory failed", ex));
        if (sessionFactory == null) {
            throw new IllegalStateException("admin sql session factory missing");
        }
        return sessionFactory;
    }
}
