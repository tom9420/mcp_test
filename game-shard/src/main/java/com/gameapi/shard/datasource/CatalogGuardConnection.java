package com.gameapi.shard.datasource;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Locale;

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
