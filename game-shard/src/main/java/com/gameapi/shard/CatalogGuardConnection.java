package com.gameapi.shard;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Locale;
import java.util.Objects;

/**
 * 禁止切换 catalog 的连接包装。SQL 必须使用 wallet_xx.table 前缀。用 JDK 代理拦截 {@link Connection}，避免在单一类型上展开全部
 * JDBC 方法。 REDLINE-ALLOW: shard infrastructure JDBC wrapper, not a business/DAO store.
 */
public final class CatalogGuardConnection implements InvocationHandler {

    /** 拦截 catalog 切换。 */
    private static final String SET_CATALOG = "setCatalog";

    /** 拦截 schema 切换。 */
    private static final String SET_SCHEMA = "setSchema";

    /** 预编译 SQL。 */
    private static final String PREPARE_STATEMENT = "prepareStatement";

    /** 预编译调用。 */
    private static final String PREPARE_CALL = "prepareCall";

    /** 本地 SQL 转换。 */
    private static final String NATIVE_SQL = "nativeSQL";

    /** 解包。 */
    private static final String UNWRAP = "unwrap";

    /** 判断是否可解包。 */
    private static final String IS_WRAPPER_FOR = "isWrapperFor";

    /** Object.equals。 */
    private static final String EQUALS = "equals";

    /** Object.hashCode。 */
    private static final String HASH_CODE = "hashCode";

    /** Object.toString。 */
    private static final String TO_STRING = "toString";

    /** 反射调用失败时的统一文案。 */
    private static final String INVOKE_FAILED = "catalog guard invoke failed";

    /** 被包装的真实连接。 */
    private final Connection delegate;

    private CatalogGuardConnection(Connection delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    /**
     * 包装底层连接并返回受守卫的 {@link Connection}。
     *
     * @param delegate 真实连接
     * @return 禁止切换 catalog 的连接
     */
    public static Connection wrap(Connection delegate) {
        CatalogGuardConnection handler = new CatalogGuardConnection(delegate);
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        if (loader == null) {
            loader = ClassLoader.getSystemClassLoader();
        }
        return (Connection) Proxy.newProxyInstance(loader, new Class<?>[] {Connection.class}, handler);
    }

    /**
     * 拦截 catalog/schema 切换与 USE 语句，其余调用转给底层连接。
     *
     * @param proxy 代理连接
     * @param method 被调用方法
     * @param args 调用参数
     * @return 底层返回值
     */
    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws SQLException {
        if (Object.class.equals(method.getDeclaringClass())) {
            return invokeObjectMethod(proxy, method, args);
        }
        rejectForbiddenCall(method, args);
        String name = method.getName();
        if (UNWRAP.equals(name) || IS_WRAPPER_FOR.equals(name)) {
            return handleWrapper(proxy, name, (Class<?>) args[0]);
        }
        return invokeDelegate(method, args);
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
            throw new SQLFeatureNotSupportedException("USE is forbidden; qualify tables as wallet_xx.table");
        }
    }

    private Object invokeObjectMethod(Object proxy, Method method, Object... callArgs) throws SQLException {
        String name = method.getName();
        if (EQUALS.equals(name)) {
            Object other = callArgs == null || callArgs.length == 0 ? null : callArgs[0];
            return other != null
                    && System.identityHashCode(proxy) == System.identityHashCode(other)
                    && proxy.getClass().equals(other.getClass());
        }
        if (HASH_CODE.equals(name)) {
            return System.identityHashCode(proxy);
        }
        if (TO_STRING.equals(name)) {
            return "CatalogGuardConnection";
        }
        return invokeDelegate(method, callArgs);
    }

    private static void rejectForbiddenCall(Method method, Object... callArgs) throws SQLException {
        String name = method.getName();
        if (SET_CATALOG.equals(name)) {
            throw new SQLFeatureNotSupportedException("USE/setCatalog is forbidden; qualify tables as wallet_xx.table");
        }
        if (SET_SCHEMA.equals(name)) {
            throw new SQLFeatureNotSupportedException("setSchema is forbidden; qualify tables as wallet_xx.table");
        }
        boolean sqlMethod = PREPARE_STATEMENT.equals(name) || PREPARE_CALL.equals(name) || NATIVE_SQL.equals(name);
        if (sqlMethod && callArgs != null && callArgs.length > 0 && callArgs[0] instanceof String sql) {
            rejectUse(sql);
        }
    }

    private Object handleWrapper(Object proxy, String name, Class<?> iface) throws SQLException {
        if (UNWRAP.equals(name)) {
            if (iface.isInstance(proxy)) {
                return proxy;
            }
            return delegate.unwrap(iface);
        }
        return iface.isInstance(proxy) || delegate.isWrapperFor(iface);
    }

    private Object invokeDelegate(Method method, Object... callArgs) throws SQLException {
        try {
            return method.invoke(delegate, callArgs);
        } catch (InvocationTargetException ex) {
            throw preserveInvokeFailure(ex);
        } catch (ReflectiveOperationException ex) {
            throw new SQLException(INVOKE_FAILED, ex);
        }
    }

    private static SQLException preserveInvokeFailure(InvocationTargetException ex) throws SQLException {
        Throwable cause = ex.getCause();
        if (cause instanceof SQLException sqlException) {
            attachCause(sqlException, ex);
            throw sqlException;
        }
        if (cause instanceof RuntimeException runtimeException) {
            runtimeException.addSuppressed(ex);
            throw runtimeException;
        }
        if (cause instanceof Error error) {
            error.addSuppressed(ex);
            throw error;
        }
        return new SQLException(INVOKE_FAILED, cause == null ? ex : cause);
    }

    private static void attachCause(SQLException sqlException, InvocationTargetException ex) {
        if (sqlException.getCause() == null) {
            sqlException.initCause(ex);
            return;
        }
        sqlException.addSuppressed(ex);
    }
}
