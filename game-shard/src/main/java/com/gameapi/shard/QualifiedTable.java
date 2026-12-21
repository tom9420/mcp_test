package com.gameapi.shard;

import java.util.regex.Pattern;

/**
 * Builds explicit {@code wallet_xx.table} names. Callers must not switch catalog with USE.
 */
public final class QualifiedTable {

    private static final Pattern TABLE = Pattern.compile("[a-z][a-z0-9_]*");

    private QualifiedTable() {
    }

    public static String of(long userId, String table) {
        return of(LogicalShard.databaseName(userId), table);
    }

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
