package com.gameapi.boot.api.support;

import java.util.concurrent.atomic.AtomicInteger;
import org.apache.ibatis.cache.CacheKey;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;

/** 统计 auth_config 查询次数，用于禁止逐键 N+1。 */
@Intercepts({
    @Signature(
            type = Executor.class,
            method = "query",
            args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class}),
    @Signature(
            type = Executor.class,
            method = "query",
            args = {
                MappedStatement.class,
                Object.class,
                RowBounds.class,
                ResultHandler.class,
                CacheKey.class,
                BoundSql.class
            })
})
public final class AuthConfigSelectCounter implements Interceptor {

    private static final String AUTH_CONFIG_TABLE = "auth_config";

    private final AtomicInteger selects = new AtomicInteger();

    /**
     * 清零计数。
     */
    public void reset() {
        selects.set(0);
    }

    /**
     * 返回已统计的 auth_config 查询次数。
     *
     * @return 次数
     */
    public int count() {
        return selects.get();
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        MappedStatement statement = (MappedStatement) invocation.getArgs()[0];
        Object parameter = invocation.getArgs()[1];
        BoundSql boundSql = statement.getBoundSql(parameter);
        String sql = boundSql.getSql();
        if (sql != null && sql.toLowerCase().contains(AUTH_CONFIG_TABLE)) {
            selects.incrementAndGet();
        }
        return invocation.proceed();
    }
}
