package com.gameapi.shard;

import java.sql.Array;
import java.sql.Blob;
import java.sql.CallableStatement;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.NClob;
import java.sql.PreparedStatement;
import java.sql.SQLClientInfoException;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.SQLWarning;
import java.sql.SQLXML;
import java.sql.Savepoint;
import java.sql.ShardingKey;
import java.sql.Statement;
import java.sql.Struct;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.Executor;

/**
 * 禁止切换 catalog 的连接包装。SQL 必须使用 wallet_xx.table 前缀。
 * REDLINE-ALLOW: shard infrastructure JDBC wrapper, not a business/DAO store.
 */
public final class CatalogGuardConnection extends CatalogGuardCalls {

    /** USE 语句被拒绝时的说明。 */
    static final String USE_FORBIDDEN = "USE is forbidden; qualify tables as wallet_xx.table";

    /** setCatalog 被拒绝时的说明。 */
    static final String CATALOG_FORBIDDEN = "USE/setCatalog is forbidden; qualify tables as wallet_xx.table";

    /** setSchema 被拒绝时的说明。 */
    static final String SCHEMA_FORBIDDEN = "setSchema is forbidden; qualify tables as wallet_xx.table";

    private CatalogGuardConnection(Connection delegate) {
        super(delegate);
    }

    /**
     * 包装底层连接并返回受守卫的连接。
     *
     * @param delegate 真实连接
     * @return 禁止切换 catalog 的连接
     */
    public static Connection wrap(Connection delegate) {
        return new CatalogGuardConnection(delegate);
    }

    /**
     * 拒绝 USE 语句。
     *
     * @param sql SQL 文本
     */
    static void rejectUse(String sql) throws SQLException {
        if (sql == null) {
            return;
        }
        String normalized = sql.trim().toLowerCase(Locale.ROOT);
        if (normalized.startsWith("use ") || normalized.startsWith("use`")) {
            throw new SQLFeatureNotSupportedException(USE_FORBIDDEN);
        }
    }

    /**
     * 禁止切换 catalog。
     *
     * @param catalog catalog 名
     */
    @Override
    public void setCatalog(String catalog) throws SQLException {
        throw new SQLFeatureNotSupportedException(CATALOG_FORBIDDEN);
    }

    /**
     * 禁止切换 schema。
     *
     * @param schema schema 名
     */
    @Override
    public void setSchema(String schema) throws SQLException {
        throw new SQLFeatureNotSupportedException(SCHEMA_FORBIDDEN);
    }

    /**
     * 解包为指定类型，避免暴露未守卫连接。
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
        return getDelegate().unwrap(iface);
    }
}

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

/** 转发语句创建，并在预编译前拒绝 USE。 */
abstract class CatalogGuardStatements extends CatalogGuardSession {

    CatalogGuardStatements(Connection delegate) {
        super(delegate);
    }

    /**
     * 创建普通语句。
     *
     * @return 语句
     */
    @Override
    public Statement createStatement() throws SQLException {
        return getDelegate().createStatement();
    }

    /**
     * 创建带结果集类型的语句。
     *
     * @param resultSetType 结果集类型
     * @param resultSetConcurrency 并发模式
     * @return 语句
     */
    @Override
    public Statement createStatement(int resultSetType, int resultSetConcurrency) throws SQLException {
        return getDelegate().createStatement(resultSetType, resultSetConcurrency);
    }

    /**
     * 创建带可保持性的语句。
     *
     * @param resultSetType 结果集类型
     * @param resultSetConcurrency 并发模式
     * @param resultSetHoldability 可保持性
     * @return 语句
     */
    @Override
    public Statement createStatement(int resultSetType, int resultSetConcurrency, int resultSetHoldability)
            throws SQLException {
        return getDelegate().createStatement(resultSetType, resultSetConcurrency, resultSetHoldability);
    }

    /**
     * 预编译 SQL。
     *
     * @param sql SQL 文本
     * @return 预编译语句
     */
    @Override
    public PreparedStatement prepareStatement(String sql) throws SQLException {
        CatalogGuardConnection.rejectUse(sql);
        return getDelegate().prepareStatement(sql);
    }

    /**
     * 预编译带结果集类型的 SQL。
     *
     * @param sql SQL 文本
     * @param resultSetType 结果集类型
     * @param resultSetConcurrency 并发模式
     * @return 预编译语句
     */
    @Override
    public PreparedStatement prepareStatement(String sql, int resultSetType, int resultSetConcurrency)
            throws SQLException {
        CatalogGuardConnection.rejectUse(sql);
        return getDelegate().prepareStatement(sql, resultSetType, resultSetConcurrency);
    }

    /**
     * 预编译带可保持性的 SQL。
     *
     * @param sql SQL 文本
     * @param resultSetType 结果集类型
     * @param resultSetConcurrency 并发模式
     * @param resultSetHoldability 可保持性
     * @return 预编译语句
     */
    @Override
    public PreparedStatement prepareStatement(
            String sql, int resultSetType, int resultSetConcurrency, int resultSetHoldability) throws SQLException {
        CatalogGuardConnection.rejectUse(sql);
        return getDelegate().prepareStatement(sql, resultSetType, resultSetConcurrency, resultSetHoldability);
    }

    /**
     * 预编译并返回生成键。
     *
     * @param sql SQL 文本
     * @param autoGeneratedKeys 生成键标志
     * @return 预编译语句
     */
    @Override
    public PreparedStatement prepareStatement(String sql, int autoGeneratedKeys) throws SQLException {
        CatalogGuardConnection.rejectUse(sql);
        return getDelegate().prepareStatement(sql, autoGeneratedKeys);
    }

    /**
     * 预编译并返回指定列生成键。
     *
     * @param sql SQL 文本
     * @param columnIndexes 列下标
     * @return 预编译语句
     */
    @Override
    public PreparedStatement prepareStatement(String sql, int[] columnIndexes) throws SQLException {
        CatalogGuardConnection.rejectUse(sql);
        return getDelegate().prepareStatement(sql, columnIndexes);
    }

    /**
     * 预编译并返回指定列名生成键。
     *
     * @param sql SQL 文本
     * @param columnNames 列名
     * @return 预编译语句
     */
    @Override
    public PreparedStatement prepareStatement(String sql, String[] columnNames) throws SQLException {
        CatalogGuardConnection.rejectUse(sql);
        return getDelegate().prepareStatement(sql, columnNames);
    }
}

/** 转发调用、本地 SQL 与大对象创建。 */
abstract class CatalogGuardCalls extends CatalogGuardStatements {

    CatalogGuardCalls(Connection delegate) {
        super(delegate);
    }

    /**
     * 预编译调用。
     *
     * @param sql SQL 文本
     * @return 调用语句
     */
    @Override
    public CallableStatement prepareCall(String sql) throws SQLException {
        CatalogGuardConnection.rejectUse(sql);
        return getDelegate().prepareCall(sql);
    }

    /**
     * 预编译带结果集类型的调用。
     *
     * @param sql SQL 文本
     * @param resultSetType 结果集类型
     * @param resultSetConcurrency 并发模式
     * @return 调用语句
     */
    @Override
    public CallableStatement prepareCall(String sql, int resultSetType, int resultSetConcurrency) throws SQLException {
        CatalogGuardConnection.rejectUse(sql);
        return getDelegate().prepareCall(sql, resultSetType, resultSetConcurrency);
    }

    /**
     * 预编译带可保持性的调用。
     *
     * @param sql SQL 文本
     * @param resultSetType 结果集类型
     * @param resultSetConcurrency 并发模式
     * @param resultSetHoldability 可保持性
     * @return 调用语句
     */
    @Override
    public CallableStatement prepareCall(
            String sql, int resultSetType, int resultSetConcurrency, int resultSetHoldability) throws SQLException {
        CatalogGuardConnection.rejectUse(sql);
        return getDelegate().prepareCall(sql, resultSetType, resultSetConcurrency, resultSetHoldability);
    }

    /**
     * 转换本地 SQL。
     *
     * @param sql SQL 文本
     * @return 本地 SQL
     */
    @Override
    public String nativeSQL(String sql) throws SQLException {
        CatalogGuardConnection.rejectUse(sql);
        return getDelegate().nativeSQL(sql);
    }

    /**
     * 创建 CLOB。
     *
     * @return CLOB
     */
    @Override
    public Clob createClob() throws SQLException {
        return getDelegate().createClob();
    }

    /**
     * 创建 BLOB。
     *
     * @return BLOB
     */
    @Override
    public Blob createBlob() throws SQLException {
        return getDelegate().createBlob();
    }

    /**
     * 创建 NCLOB。
     *
     * @return NCLOB
     */
    @Override
    public NClob createNClob() throws SQLException {
        return getDelegate().createNClob();
    }

    /**
     * 创建 SQLXML。
     *
     * @return SQLXML
     */
    @Override
    public SQLXML createSQLXML() throws SQLException {
        return getDelegate().createSQLXML();
    }

    /**
     * 创建数组。
     *
     * @param typeName 类型名
     * @param elements 元素
     * @return 数组
     */
    @Override
    public Array createArrayOf(String typeName, Object[] elements) throws SQLException {
        return getDelegate().createArrayOf(typeName, elements);
    }

    /**
     * 创建结构体。
     *
     * @param typeName 类型名
     * @param attributes 属性
     * @return 结构体
     */
    @Override
    public Struct createStruct(String typeName, Object[] attributes) throws SQLException {
        return getDelegate().createStruct(typeName, attributes);
    }
}
