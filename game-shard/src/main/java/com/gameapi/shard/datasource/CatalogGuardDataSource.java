package com.gameapi.shard.datasource;

import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Objects;
import java.util.logging.Logger;
import javax.sql.DataSource;

/**
 * 拒绝 {@link Connection#setCatalog(String)}，避免连接池切换 schema。 REDLINE-ALLOW: shard infrastructure JDBC
 * wrapper, not a business/DAO store.
 */
public final class CatalogGuardDataSource implements DataSource {

    /** 被包装的真实数据源。 */
    private final DataSource delegate;

    /**
     * 包装底层数据源。
     *
     * @param delegate 真实数据源
     */
    public CatalogGuardDataSource(DataSource delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    /**
     * 返回禁止切换 catalog 的连接。
     *
     * @return 受守卫连接
     */
    @Override
    public Connection getConnection() throws SQLException {
        return CatalogGuardConnection.wrap(delegate.getConnection());
    }

    /**
     * 使用指定账号返回禁止切换 catalog 的连接。
     *
     * @param username 用户名
     * @param password 密码
     * @return 受守卫连接
     */
    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        return CatalogGuardConnection.wrap(delegate.getConnection(username, password));
    }

    /**
     * 返回底层日志写出器。
     *
     * @return 日志写出器
     */
    @Override
    public PrintWriter getLogWriter() throws SQLException {
        return delegate.getLogWriter();
    }

    /**
     * 设置底层日志写出器。
     *
     * @param out 日志写出器
     */
    @Override
    public void setLogWriter(PrintWriter out) throws SQLException {
        delegate.setLogWriter(out);
    }

    /**
     * 设置登录超时秒数。
     *
     * @param seconds 超时秒数
     */
    @Override
    public void setLoginTimeout(int seconds) throws SQLException {
        delegate.setLoginTimeout(seconds);
    }

    /**
     * 返回登录超时秒数。
     *
     * @return 超时秒数
     */
    @Override
    public int getLoginTimeout() throws SQLException {
        return delegate.getLoginTimeout();
    }

    /**
     * 返回父日志器。
     *
     * @return 父日志器
     */
    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        return delegate.getParentLogger();
    }

    /**
     * 解包为指定类型。
     *
     * @param iface 目标类型
     * @param <T> 目标类型
     * @return 解包结果
     */
    @Override
    public <T> T unwrap(Class<T> iface) throws SQLException {
        if (iface.isInstance(this)) {
            return iface.cast(this);
        }
        return delegate.unwrap(iface);
    }

    /**
     * 判断是否可解包为指定类型。
     *
     * @param iface 目标类型
     * @return 可解包时返回 true
     */
    @Override
    public boolean isWrapperFor(Class<?> iface) throws SQLException {
        return iface.isInstance(this) || delegate.isWrapperFor(iface);
    }
}
