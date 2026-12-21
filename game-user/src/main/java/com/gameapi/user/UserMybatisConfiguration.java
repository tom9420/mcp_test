package com.gameapi.user;

import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import com.gameapi.shard.UserDataSourceProperties;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 用户库 MyBatis-Plus 会话。仅在用户数据源存在时生效。 */
@Configuration
@ConditionalOnProperty(prefix = UserDataSourceProperties.PREFIX, name = "jdbc-url")
@MapperScan(basePackages = "com.gameapi.user.mapper", sqlSessionFactoryRef = "userSqlSessionFactory")
public class UserMybatisConfiguration {

    /** 会话工厂创建失败。 */
    private static final String FACTORY_FAILED = "user sql session factory failed";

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
        return openSessionFactory(factory);
    }

    private static SqlSessionFactory openSessionFactory(MybatisSqlSessionFactoryBean factory) {
        try {
            Method getObject = factory.getClass().getMethod("getObject");
            Object created = getObject.invoke(factory);
            if (!(created instanceof SqlSessionFactory sessionFactory)) {
                throw new IllegalStateException("user sql session factory missing");
            }
            return sessionFactory;
        } catch (InvocationTargetException ex) {
            throw new IllegalStateException(FACTORY_FAILED, ex.getCause());
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(FACTORY_FAILED, ex);
        }
    }
}
