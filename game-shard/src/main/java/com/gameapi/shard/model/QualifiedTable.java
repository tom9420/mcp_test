package com.gameapi.shard.model;

import com.gameapi.shard.routing.LogicalShard;
import java.util.regex.Pattern;

/** 构造显式 {@code wallet_xx.table} 表名。调用方不得用 USE 切换 catalog。 */
public final class QualifiedTable {

    /** 合法表名模式。 */
    private static final Pattern TABLE = Pattern.compile("[a-z][a-z0-9_]*");

    private QualifiedTable() {
        // 禁止实例化。
    }

    /**
     * 按用户构造限定表名。
     *
     * @param userId 用户 ID
     * @param table 表名
     * @return 限定表名
     */
    public static String of(long userId, String table) {
        return of(LogicalShard.databaseName(userId), table);
    }

    /**
     * 按逻辑库构造限定表名。
     *
     * @param logicalDb 逻辑库名
     * @param table 表名
     * @return 限定表名
     */
    public static String of(String logicalDb, String table) {
        if (logicalDb == null || !logicalDb.matches("wallet_\\d{2}")) {
            throw new IllegalArgumentException("logicalDb must be wallet_00 .. wallet_63");
        }
        if (table == null || !TABLE.matcher(table).matches()) {
            throw new IllegalArgumentException("invalid table name");
        }
        return logicalDb + "." + table;
    }
}
