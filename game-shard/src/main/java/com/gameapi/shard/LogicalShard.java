package com.gameapi.shard;

/**
 * Fixed 64-way logical shard. Hash must stay stable after launch.
 */
public final class LogicalShard {

    public static final int COUNT = 64;

    private LogicalShard() {
    }

    public static int indexOf(long userId) {
        return Long.hashCode(userId) & (COUNT - 1);
    }

    public static String databaseName(long userId) {
        return databaseName(indexOf(userId));
    }

    public static String databaseName(int shardIndex) {
        if (shardIndex < 0 || shardIndex >= COUNT) {
            throw new IllegalArgumentException("shardIndex out of range: " + shardIndex);
        }
        return String.format("wallet_%02d", shardIndex);
    }
}
