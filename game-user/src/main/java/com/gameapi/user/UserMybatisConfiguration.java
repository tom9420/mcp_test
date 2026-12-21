package com.gameapi.user;

import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import com.gameapi.shard.UserDataSourceProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * User-db MyBatis-Plus session. Active only when the user datasource exists.
 */
@Configuration
@ConditionalOnProperty(prefix = UserDataSourceProperties.PREFIX, name = "jdbc-url")
@MapperScan(basePackages = "com.gameapi.user.mapper", sqlSessionFactoryRef = "userSqlSessionFactory")
public class UserMybatisConfiguration {

    @Bean
    public SqlSessionFactory userSqlSessionFactory(@Qualifier("userDataSource") DataSource userDataSource)
            throws Exception {
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(userDataSource);
        return factory.getObject();
    }
}
