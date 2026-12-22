package com.gameapi.shard.datasource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLClientInfoException;
import java.sql.SQLException;
import java.sql.SQLWarning;
import java.sql.Savepoint;
import java.sql.ShardingKey;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.Executor;

/** 转发连接生命周期与会话属性。 */
abstract class CatalogGuardSession implements Connection {

    private final Connection delegate;

    CatalogGuardSession(Connection delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    /**
     * 返回底层连接。
     *
     * @return 真实连接
     */
    final Connection getDelegate() {
        return delegate;
    }

    /** 提交当前事务。 */
    @Override
    public void commit() throws SQLException {
        delegate.commit();
    }

    /** 回滚当前事务。 */
    @Override
    public void rollback() throws SQLException {
        delegate.rollback();
    }

    /**
     * 回滚到保存点。
     *
     * @param savepoint 保存点
     */
    @Override
    public void rollback(Savepoint savepoint) throws SQLException {
        delegate.rollback(savepoint);
    }

    /** 关闭连接。 */
    @Override
    public void close() throws SQLException {
        delegate.close();
    }

    /** 清除警告。 */
    @Override
    public void clearWarnings() throws SQLException {
        delegate.clearWarnings();
    }

    /**
     * 释放保存点。
     *
     * @param savepoint 保存点
     */
    @Override
    public void releaseSavepoint(Savepoint savepoint) throws SQLException {
        delegate.releaseSavepoint(savepoint);
    }

    /**
     * 中止连接。
     *
     * @param executor 执行器
     */
    @Override
    public void abort(Executor executor) throws SQLException {
        delegate.abort(executor);
    }

    /** 开始请求。 */
    @Override
    public void beginRequest() throws SQLException {
        delegate.beginRequest();
    }

    /** 结束请求。 */
    @Override
    public void endRequest() throws SQLException {
        delegate.endRequest();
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

    /**
     * 设置自动提交。
     *
     * @param autoCommit 是否自动提交
     */
    @Override
    public void setAutoCommit(boolean autoCommit) throws SQLException {
        delegate.setAutoCommit(autoCommit);
    }

    /**
     * 返回自动提交。
     *
     * @return 自动提交时为 true
     */
    @Override
    public boolean getAutoCommit() throws SQLException {
        return delegate.getAutoCommit();
    }

    /**
     * 返回连接是否关闭。
     *
     * @return 已关闭时为 true
     */
    @Override
    public boolean isClosed() throws SQLException {
        return delegate.isClosed();
    }

    /**
     * 返回元数据。
     *
     * @return 元数据
     */
    @Override
    public DatabaseMetaData getMetaData() throws SQLException {
        return delegate.getMetaData();
    }

    /**
     * 设置只读。
     *
     * @param readOnly 是否只读
     */
    @Override
    public void setReadOnly(boolean readOnly) throws SQLException {
        delegate.setReadOnly(readOnly);
    }

    /**
     * 返回是否只读。
     *
     * @return 只读时为 true
     */
    @Override
    public boolean isReadOnly() throws SQLException {
        return delegate.isReadOnly();
    }

    /**
     * 返回当前 catalog。
     *
     * @return catalog
     */
    @Override
    public String getCatalog() throws SQLException {
        return delegate.getCatalog();
    }

    /**
     * 设置事务隔离级别。
     *
     * @param level 隔离级别
     */
    @Override
    public void setTransactionIsolation(int level) throws SQLException {
        delegate.setTransactionIsolation(level);
    }

    /**
     * 返回事务隔离级别。
     *
     * @return 隔离级别
     */
    @Override
    public int getTransactionIsolation() throws SQLException {
        return delegate.getTransactionIsolation();
    }

    /**
     * 返回警告。
     *
     * @return 警告
     */
    @Override
    public SQLWarning getWarnings() throws SQLException {
        return delegate.getWarnings();
    }

    /**
     * 返回类型映射。
     *
     * @return 类型映射
     */
    @Override
    public Map<String, Class<?>> getTypeMap() throws SQLException {
        return delegate.getTypeMap();
    }

    /**
     * 设置类型映射。
     *
     * @param map 类型映射
     */
    @Override
    public void setTypeMap(Map<String, Class<?>> map) throws SQLException {
        delegate.setTypeMap(map);
    }

    /**
     * 设置可保持性。
     *
     * @param holdability 可保持性
     */
    @Override
    public void setHoldability(int holdability) throws SQLException {
        delegate.setHoldability(holdability);
    }

    /**
     * 返回可保持性。
     *
     * @return 可保持性
     */
    @Override
    public int getHoldability() throws SQLException {
        return delegate.getHoldability();
    }

    /**
     * 创建保存点。
     *
     * @return 保存点
     */
    @Override
    public Savepoint setSavepoint() throws SQLException {
        return delegate.setSavepoint();
    }

    /**
     * 创建命名保存点。
     *
     * @param name 保存点名
     * @return 保存点
     */
    @Override
    public Savepoint setSavepoint(String name) throws SQLException {
        return delegate.setSavepoint(name);
    }

    /**
     * 检查连接是否有效。
     *
     * @param timeout 超时秒数
     * @return 有效时为 true
     */
    @Override
    public boolean isValid(int timeout) throws SQLException {
        return delegate.isValid(timeout);
    }

    /**
     * 设置客户端信息。
     *
     * @param name 名称
     * @param value 值
     */
    @Override
    public void setClientInfo(String name, String value) throws SQLClientInfoException {
        delegate.setClientInfo(name, value);
    }

    /**
     * 设置客户端信息。
     *
     * @param properties 属性
     */
    @Override
    public void setClientInfo(Properties properties) throws SQLClientInfoException {
        delegate.setClientInfo(properties);
    }

    /**
     * 返回客户端信息。
     *
     * @param name 名称
     * @return 值
     */
    @Override
    public String getClientInfo(String name) throws SQLException {
        return delegate.getClientInfo(name);
    }

    /**
     * 返回全部客户端信息。
     *
     * @return 属性
     */
    @Override
    public Properties getClientInfo() throws SQLException {
        return delegate.getClientInfo();
    }

    /**
     * 返回当前 schema。
     *
     * @return schema
     */
    @Override
    public String getSchema() throws SQLException {
        return delegate.getSchema();
    }

    /**
     * 设置网络超时。
     *
     * @param executor 执行器
     * @param milliseconds 超时毫秒
     */
    @Override
    public void setNetworkTimeout(Executor executor, int milliseconds) throws SQLException {
        delegate.setNetworkTimeout(executor, milliseconds);
    }

    /**
     * 返回网络超时。
     *
     * @return 超时毫秒
     */
    @Override
    public int getNetworkTimeout() throws SQLException {
        return delegate.getNetworkTimeout();
    }

    /**
     * 设置分片键。
     *
     * @param shardingKey 分片键
     * @param superShardingKey 超级分片键
     */
    @Override
    public void setShardingKey(ShardingKey shardingKey, ShardingKey superShardingKey) throws SQLException {
        delegate.setShardingKey(shardingKey, superShardingKey);
    }

    /**
     * 设置分片键。
     *
     * @param shardingKey 分片键
     */
    @Override
    public void setShardingKey(ShardingKey shardingKey) throws SQLException {
        delegate.setShardingKey(shardingKey);
    }

    /**
     * 在有效时设置分片键。
     *
     * @param shardingKey 分片键
     * @param superShardingKey 超级分片键
     * @param timeout 超时秒数
     * @return 设置成功时为 true
     */
    @Override
    public boolean setShardingKeyIfValid(ShardingKey shardingKey, ShardingKey superShardingKey, int timeout)
            throws SQLException {
        return delegate.setShardingKeyIfValid(shardingKey, superShardingKey, timeout);
    }

    /**
     * 在有效时设置分片键。
     *
     * @param shardingKey 分片键
     * @param timeout 超时秒数
     * @return 设置成功时为 true
     */
    @Override
    public boolean setShardingKeyIfValid(ShardingKey shardingKey, int timeout) throws SQLException {
        return delegate.setShardingKeyIfValid(shardingKey, timeout);
    }
}
