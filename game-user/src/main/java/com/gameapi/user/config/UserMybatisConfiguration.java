package com.gameapi.user.config;

import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import com.gameapi.shard.config.UserDataSourceProperties;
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

/** 用户库 MyBatis-Plus 会话。仅在用户数据源存在时生效。 */
@Configuration
@ConditionalOnProperty(prefix = UserDataSourceProperties.PREFIX, name = "jdbc-url")
@MapperScan(
        basePackages = {
            "com.gameapi.user.mapper",
            "com.gameapi.user.login.mapper",
            "com.gameapi.user.bank.mapper",
            "com.gameapi.user.restriction.mapper",
            "com.gameapi.user.admin.mapper"
        },
        sqlSessionFactoryRef = "userSqlSessionFactory")
public class UserMybatisConfiguration {

    /**
     * 创建用户库 SqlSessionFactory。
     *
     * @param userDataSource 用户库数据源
     * @return SqlSessionFactory
     */
    @Bean
    public SqlSessionFactory userSqlSessionFactory(@Qualifier("userDataSource") DataSource userDataSource) {
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(userDataSource);
        try {
            factory.setMapperLocations(
                    new PathMatchingResourcePatternResolver().getResources("classpath*:mapper/user/**/*.xml"));
        } catch (IOException ex) {
            throw new IllegalStateException("user mapper locations failed", ex);
        }
        SqlSessionFactory sessionFactory = ThrowingSupplier.of(factory::getObject)
                .get((message, ex) -> new IllegalStateException("user sql session factory failed", ex));
        if (sessionFactory == null) {
            throw new IllegalStateException("user sql session factory missing");
        }
        return sessionFactory;
    }
}
