package com.gameapi.shard;

/**
 * Holds the current wallet {@code user_id} so routing and dynamic table names stay aligned.
 */
public final class WalletShardContext {

    public static final String USER_ID_REQUIRED = "wallet shard userId is required";

    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();

    private WalletShardContext() {
    }

    public static void setUserId(long userId) {
        USER_ID.set(userId);
    }

    public static Long userId() {
        return USER_ID.get();
    }

    public static String logicalDb() {
        Long userId = USER_ID.get();
        if (userId == null) {
            throw new IllegalStateException(USER_ID_REQUIRED);
        }
        return LogicalShard.databaseName(userId);
    }

    public static void clear() {
        USER_ID.remove();
    }
}
