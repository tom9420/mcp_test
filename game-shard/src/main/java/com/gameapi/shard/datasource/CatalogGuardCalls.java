package com.gameapi.shard.datasource;

import java.sql.Array;
import java.sql.Blob;
import java.sql.CallableStatement;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.NClob;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Struct;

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
